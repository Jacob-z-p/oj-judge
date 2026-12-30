package com.ojjudge.worker.judge;

import com.ojjudge.common.enums.Verdict;
import com.ojjudge.worker.repo.ProblemAcceptRepository;
import com.ojjudge.worker.repo.ProblemRepository;
import com.ojjudge.worker.repo.SubmissionRepository;
import com.ojjudge.worker.repo.UserRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * 在同一事务内回写判题结果并按固定顺序累加统计。影响 0 行时不做统计。不修改题目 {@code updated_at}。
 *
 * @author jacobzp
 */
@Component
public class JudgeResultWriter {

    private static final Logger log = LoggerFactory.getLogger(JudgeResultWriter.class);

    private final SubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final ProblemAcceptRepository problemAcceptRepository;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    public JudgeResultWriter(
            SubmissionRepository submissionRepository,
            ProblemRepository problemRepository,
            UserRepository userRepository,
            ProblemAcceptRepository problemAcceptRepository,
            PlatformTransactionManager transactionManager,
            ObjectMapper objectMapper) {
        this.submissionRepository = submissionRepository;
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.problemAcceptRepository = problemAcceptRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.objectMapper = objectMapper;
    }

    /**
     * 回写 {@code FINISHED} 结果。仅当租约匹配时更新统计。
     *
     * @param submissionId 提交 ID
     * @param problemId 题目 ID
     * @param userId 用户 ID
     * @param leaseToken 当前租约
     * @param outcome 判定结果
     * @return 本次回写生效时为 {@code true}
     */
    public boolean writeFinished(
            long submissionId,
            long problemId,
            long userId,
            String leaseToken,
            JudgeOutcome outcome) {
        Boolean written =
                transactionTemplate.execute(status ->
                        writeFinishedInTx(submissionId, problemId, userId, leaseToken, outcome));
        return Boolean.TRUE.equals(written);
    }

    private boolean writeFinishedInTx(
            long submissionId,
            long problemId,
            long userId,
            String leaseToken,
            JudgeOutcome outcome) {
        String judgeInfoJson = toJson(outcome);
        int updated =
                submissionRepository.finishJudging(
                        submissionId,
                        leaseToken,
                        outcome.verdict().name(),
                        outcome.timeUsedMs(),
                        outcome.memoryUsedKb(),
                        outcome.failedCaseSeq(),
                        outcome.message(),
                        judgeInfoJson,
                        LocalDateTime.now());
        if (updated == 0) {
            log.info("Skip statistics because lease write missed");
            return false;
        }

        int acceptDelta = outcome.verdict() == Verdict.AC ? 1 : 0;
        problemRepository.incrementFinishedStats(problemId, acceptDelta);
        userRepository.incrementSubmitCount(userId);
        if (outcome.verdict() == Verdict.AC) {
            int inserted =
                    problemAcceptRepository.insertIgnore(userId, problemId, LocalDateTime.now());
            if (inserted == 1) {
                userRepository.incrementSolvedCount(userId);
            }
        }
        return true;
    }

    private String toJson(JudgeOutcome outcome) {
        try {
            return objectMapper.writeValueAsString(outcome.judgeInfo());
        } catch (JacksonException ex) {
            throw new IllegalStateException("failed to serialize judge_info", ex);
        }
    }
}
