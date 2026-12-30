package com.ojjudge.worker.judge;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.common.judge.JudgeStreams;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteRequest;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.common.web.TraceIdFilter;
import com.ojjudge.worker.queue.JudgeStreamGateway;
import com.ojjudge.worker.repo.ProblemCaseData;
import com.ojjudge.worker.repo.ProblemJudgeData;
import com.ojjudge.worker.repo.ProblemRepository;
import com.ojjudge.worker.repo.SubmissionRecord;
import com.ojjudge.worker.repo.SubmissionRepository;
import com.ojjudge.worker.sandbox.SandboxCallException;
import com.ojjudge.worker.sandbox.SandboxClient;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Service;

/**
 * 单条消息处理：解析、领取、读题、调用沙箱、判定、回写。调用沙箱期间不持有数据库事务。
 *
 * @author jacobzp
 */
@Service
public class JudgeService {

    static final String MDC_SUBMISSION_ID = "submissionId";

    private static final Logger log = LoggerFactory.getLogger(JudgeService.class);

    private final SubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final SandboxClient sandboxClient;
    private final JudgeResultWriter judgeResultWriter;
    private final JudgeStreamGateway streamGateway;
    private final RetryPolicy retryPolicy;

    public JudgeService(
            SubmissionRepository submissionRepository,
            ProblemRepository problemRepository,
            SandboxClient sandboxClient,
            JudgeResultWriter judgeResultWriter,
            JudgeStreamGateway streamGateway,
            RetryPolicy retryPolicy) {
        this.submissionRepository = submissionRepository;
        this.problemRepository = problemRepository;
        this.sandboxClient = sandboxClient;
        this.judgeResultWriter = judgeResultWriter;
        this.streamGateway = streamGateway;
        this.retryPolicy = retryPolicy;
    }

    /**
     * 处理一条 Stream 消息。返回 {@code true} 表示可以确认消息。
     *
     * @param record Redis 消息
     * @return 可以 ACK 时为 {@code true}
     */
    public boolean handle(MapRecord<String, String, String> record) {
        Map<String, String> fields = record.getValue();
        String submissionIdText =
                fields == null ? null : fields.get(JudgeStreams.FIELD_SUBMISSION_ID);
        String traceId =
                resolveTraceId(fields == null ? null : fields.get(JudgeStreams.FIELD_TRACE_ID));
        MDC.put(TraceIdFilter.MDC_KEY, traceId);
        try {
            Long submissionId = parseSubmissionId(submissionIdText);
            if (submissionId == null) {
                log.warn("Drop invalid judge message id={}", record.getId());
                return true;
            }
            MDC.put(MDC_SUBMISSION_ID, String.valueOf(submissionId));
            return process(submissionId, traceId);
        } finally {
            MDC.remove(MDC_SUBMISSION_ID);
            MDC.remove(TraceIdFilter.MDC_KEY);
        }
    }

    boolean process(long submissionId, String traceId) {
        String leaseToken = UUID.randomUUID().toString().replace("-", "");
        try {
            if (!submissionRepository.claim(submissionId, leaseToken)) {
                log.info("Skip claim because submission is missing, running or finished");
                return true;
            }
            log.info("Claimed submission");
            Optional<SubmissionRecord> loaded = submissionRepository.findById(submissionId);
            if (loaded.isEmpty()) {
                return true;
            }
            SubmissionRecord submission = loaded.get();
            return judgeClaimed(submission, leaseToken, traceId);
        } catch (DataAccessException ex) {
            log.error("Database error while judging, leave message pending", ex);
            return false;
        }
    }

    private boolean judgeClaimed(SubmissionRecord submission, String leaseToken, String traceId) {
        JudgeLanguage language = JudgeLanguage.fromCode(submission.language());
        if (language == null) {
            return failPermanently(submission.id(), leaseToken, "UNSUPPORTED_LANGUAGE");
        }
        Optional<ProblemJudgeData> problem = problemRepository.findById(submission.problemId());
        if (problem.isEmpty()) {
            return failPermanently(submission.id(), leaseToken, "PROBLEM_MISSING");
        }
        List<ProblemCaseData> cases = problemRepository.findCases(submission.problemId());
        if (cases.isEmpty()) {
            return failPermanently(submission.id(), leaseToken, "NO_CASES");
        }
        if (cases.size() > JudgeLimits.MAX_CASES) {
            return failPermanently(submission.id(), leaseToken, "NO_CASES");
        }

        ExecuteRequest request = buildRequest(submission, language, problem.get(), cases);
        ExecuteResponse response;
        try {
            response = sandboxClient.execute(request, traceId);
        } catch (SandboxCallException ex) {
            log.warn(
                    "Sandbox call failed retryable={} reason={}",
                    ex.isRetryable(),
                    ex.getReason(),
                    ex);
            if (!ex.isRetryable()) {
                return failPermanently(submission.id(), leaseToken, ex.getReason());
            }
            return retryOrFail(submission, leaseToken, ex.getReason());
        } catch (RuntimeException ex) {
            log.warn("Unexpected error while calling sandbox", ex);
            return retryOrFail(submission, leaseToken, "SANDBOX_UNAVAILABLE");
        }

        List<ExecuteCase> requestCases = request.cases();
        if (!ResponseValidator.isValid(requestCases, response)) {
            log.warn("Sandbox response failed validation");
            return retryOrFail(submission, leaseToken, "SANDBOX_BAD_RESPONSE");
        }

        List<String> expected = new ArrayList<>(cases.size());
        for (ProblemCaseData problemCase : cases) {
            expected.add(problemCase.output());
        }
        JudgeOutcome outcome =
                VerdictEvaluator.evaluate(
                        problem.get().timeLimitMs(),
                        problem.get().memoryLimitKb(),
                        expected,
                        response);
        try {
            boolean written =
                    judgeResultWriter.writeFinished(
                            submission.id(),
                            submission.problemId(),
                            submission.userId(),
                            leaseToken,
                            outcome);
            if (written) {
                log.info("Finished submission verdict={}", outcome.verdict());
            } else {
                log.info("Lease lost before writing result");
            }
            return true;
        } catch (DataAccessException ex) {
            log.error("Failed to write judge result, leave message pending", ex);
            return false;
        }
    }

    /**
     * 租约过期后由恢复任务调用，沿用原租约令牌做重试或失败。
     *
     * @param submissionId 提交 ID
     * @param leaseToken 过期租约
     * @param retryCount 当前重试次数
     */
    public void recoverExpiredLease(long submissionId, String leaseToken, int retryCount) {
        MDC.put(MDC_SUBMISSION_ID, String.valueOf(submissionId));
        try {
            SubmissionRecord snapshot =
                    new SubmissionRecord(
                            submissionId, 0, 0, "", "", "JUDGING", retryCount, leaseToken);
            retryOrFail(snapshot, leaseToken, "LEASE_EXPIRED");
        } finally {
            MDC.remove(MDC_SUBMISSION_ID);
        }
    }

    private boolean retryOrFail(SubmissionRecord submission, String leaseToken, String reason) {
        try {
            if (retryPolicy.canRetry(submission.retryCount())) {
                int nextRetry = submission.retryCount() + 1;
                int delay = retryPolicy.backoffSeconds(nextRetry);
                boolean updated =
                        submissionRepository.scheduleRetry(submission.id(), leaseToken, delay);
                if (updated) {
                    log.info(
                            "Scheduled retry retryCount={} delaySeconds={} reason={}",
                            nextRetry,
                            delay,
                            reason);
                }
                return true;
            }
            return failPermanently(submission.id(), leaseToken, reason);
        } catch (DataAccessException ex) {
            log.error("Failed to persist retry decision, leave message pending", ex);
            return false;
        }
    }

    private boolean failPermanently(long submissionId, String leaseToken, String reason) {
        try {
            boolean updated =
                    submissionRepository.markFailed(submissionId, leaseToken, LocalDateTime.now());
            if (updated) {
                int retryCount = submissionRepository.currentRetryCount(submissionId);
                streamGateway.writeDeadLetter(submissionId, reason, retryCount);
                log.info("Marked submission FAILED reason={}", reason);
            }
            return true;
        } catch (DataAccessException ex) {
            log.error("Failed to mark submission FAILED, leave message pending", ex);
            return false;
        }
    }

    private static ExecuteRequest buildRequest(
            SubmissionRecord submission,
            JudgeLanguage language,
            ProblemJudgeData problem,
            List<ProblemCaseData> cases) {
        List<ExecuteCase> executeCases = new ArrayList<>(cases.size());
        for (ProblemCaseData problemCase : cases) {
            executeCases.add(
                    new ExecuteCase(
                            problemCase.seq(),
                            problemCase.input() == null ? "" : problemCase.input(),
                            JudgeTexts.outputLimitFor(problemCase.output())));
        }
        return new ExecuteRequest(
                String.valueOf(submission.id()),
                language,
                submission.code(),
                problem.timeLimitMs(),
                problem.memoryLimitKb(),
                executeCases);
    }

    static Long parseSubmissionId(String text) {
        if (text == null
                || text.isBlank()
                || text.length() > JudgeLimits.SUBMISSION_ID_MAX_DIGITS) {
            return null;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) {
                return null;
            }
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static String resolveTraceId(String inbound) {
        if (inbound == null || inbound.isBlank()) {
            return JudgeStreamGateway.newTraceId();
        }
        return inbound.trim();
    }
}
