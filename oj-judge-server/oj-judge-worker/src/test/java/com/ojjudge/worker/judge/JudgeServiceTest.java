package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.judge.JudgeStreams;
import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.CompileResult;
import com.ojjudge.common.sandbox.ExecuteRequest;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.worker.config.JudgeProperties;
import com.ojjudge.worker.queue.JudgeStreamGateway;
import com.ojjudge.worker.repo.ProblemCaseData;
import com.ojjudge.worker.repo.ProblemJudgeData;
import com.ojjudge.worker.repo.ProblemRepository;
import com.ojjudge.worker.repo.SubmissionRecord;
import com.ojjudge.worker.repo.SubmissionRepository;
import com.ojjudge.worker.sandbox.SandboxCallException;
import com.ojjudge.worker.sandbox.SandboxClient;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamRecords;

/**
 * 领取、判定回写、重试与不可重试失败。
 *
 * @author jacobzp
 */
@ExtendWith(MockitoExtension.class)
class JudgeServiceTest {

    @Mock private SubmissionRepository submissionRepository;
    @Mock private ProblemRepository problemRepository;
    @Mock private SandboxClient sandboxClient;
    @Mock private JudgeResultWriter judgeResultWriter;
    @Mock private JudgeStreamGateway streamGateway;

    private JudgeService judgeService;

    @BeforeEach
    void setUp() {
        judgeService =
                new JudgeService(
                        submissionRepository,
                        problemRepository,
                        sandboxClient,
                        judgeResultWriter,
                        streamGateway,
                        new RetryPolicy(new JudgeProperties()));
    }

    @Test
    void invalidMessageIsAcknowledgedWithoutClaim() {
        assertTrue(judgeService.handle(record("abc", "t")));
        verify(submissionRepository, never()).claim(anyLong(), anyString());
    }

    @Test
    void finishedOrRunningSubmissionIsAcknowledged() {
        when(submissionRepository.claim(eq(3001L), anyString())).thenReturn(false);
        assertTrue(judgeService.handle(record("3001", "t")));
        verify(sandboxClient, never()).execute(any(), anyString());
    }

    @Test
    void acceptedOutputWritesFinishedResult() {
        stubClaimedSubmission(0);
        when(sandboxClient.execute(any(ExecuteRequest.class), eq("trace")))
                .thenReturn(okResponse("3\n"));
        when(judgeResultWriter.writeFinished(
                        eq(3001L), eq(2001L), eq(1001L), anyString(), any(JudgeOutcome.class)))
                .thenReturn(true);

        assertTrue(judgeService.handle(record("3001", "trace")));

        ArgumentCaptor<JudgeOutcome> captor = ArgumentCaptor.forClass(JudgeOutcome.class);
        verify(judgeResultWriter)
                .writeFinished(eq(3001L), eq(2001L), eq(1001L), anyString(), captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(
                com.ojjudge.common.enums.Verdict.AC, captor.getValue().verdict());
    }

    @Test
    void sandboxUnavailableSchedulesRetry() {
        stubClaimedSubmission(0);
        when(sandboxClient.execute(any(ExecuteRequest.class), anyString()))
                .thenThrow(new SandboxCallException(true, "SANDBOX_UNAVAILABLE", "down"));
        when(submissionRepository.scheduleRetry(eq(3001L), anyString(), eq(2))).thenReturn(true);

        assertTrue(judgeService.handle(record("3001", "trace")));
        verify(submissionRepository).scheduleRetry(eq(3001L), anyString(), eq(2));
        verify(judgeResultWriter, never())
                .writeFinished(anyLong(), anyLong(), anyLong(), anyString(), any());
    }

    @Test
    void unauthorizedSandboxFailsImmediately() {
        stubClaimedSubmission(0);
        when(sandboxClient.execute(any(ExecuteRequest.class), anyString()))
                .thenThrow(new SandboxCallException(false, "SANDBOX_UNAUTHORIZED", "401"));
        when(submissionRepository.markFailed(eq(3001L), anyString(), any())).thenReturn(true);
        when(submissionRepository.currentRetryCount(3001L)).thenReturn(0);

        assertTrue(judgeService.handle(record("3001", "trace")));
        verify(streamGateway).writeDeadLetter(3001L, "SANDBOX_UNAUTHORIZED", 0);
    }

    @Test
    void exhaustedRetriesMarkFailed() {
        stubClaimedSubmission(2);
        when(sandboxClient.execute(any(ExecuteRequest.class), anyString()))
                .thenThrow(new SandboxCallException(true, "SANDBOX_UNAVAILABLE", "down"));
        when(submissionRepository.markFailed(eq(3001L), anyString(), any())).thenReturn(true);
        when(submissionRepository.currentRetryCount(3001L)).thenReturn(2);

        assertTrue(judgeService.handle(record("3001", "trace")));
        verify(submissionRepository, never()).scheduleRetry(anyLong(), anyString(), anyInt());
        verify(streamGateway).writeDeadLetter(3001L, "SANDBOX_UNAVAILABLE", 2);
    }

    @Test
    void missingCasesFailWithoutCallingSandbox() {
        when(submissionRepository.claim(eq(3001L), anyString())).thenReturn(true);
        when(submissionRepository.findById(3001L))
                .thenReturn(
                        Optional.of(
                                new SubmissionRecord(
                                        3001L,
                                        2001L,
                                        1001L,
                                        "cpp",
                                        "int main(){}",
                                        "JUDGING",
                                        0,
                                        "tok")));
        when(problemRepository.findById(2001L))
                .thenReturn(Optional.of(new ProblemJudgeData(2001L, 1000, 262144)));
        when(problemRepository.findCases(2001L)).thenReturn(List.of());
        when(submissionRepository.markFailed(eq(3001L), anyString(), any())).thenReturn(true);
        when(submissionRepository.currentRetryCount(3001L)).thenReturn(0);

        assertTrue(judgeService.handle(record("3001", "trace")));
        verify(sandboxClient, never()).execute(any(), anyString());
        verify(streamGateway).writeDeadLetter(3001L, "NO_CASES", 0);
    }

    @Test
    void databaseFailureLeavesMessagePending() {
        when(submissionRepository.claim(eq(3001L), anyString()))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("db"));
        assertFalse(judgeService.handle(record("3001", "trace")));
    }

    private void stubClaimedSubmission(int retryCount) {
        when(submissionRepository.claim(eq(3001L), anyString())).thenReturn(true);
        when(submissionRepository.findById(3001L))
                .thenReturn(
                        Optional.of(
                                new SubmissionRecord(
                                        3001L,
                                        2001L,
                                        1001L,
                                        JudgeLanguage.cpp.getCode(),
                                        "int main(){}",
                                        "JUDGING",
                                        retryCount,
                                        "tok")));
        when(problemRepository.findById(2001L))
                .thenReturn(Optional.of(new ProblemJudgeData(2001L, 1000, 262144)));
        when(problemRepository.findCases(2001L))
                .thenReturn(List.of(new ProblemCaseData(1, "1 2\n", "3\n")));
    }

    private static ExecuteResponse okResponse(String stdout) {
        return new ExecuteResponse(
                new CompileResult(true, ""),
                List.of(new CaseExecResult(1, CaseExecStatus.OK, stdout, "", 3, 3584, 0)));
    }

    private static MapRecord<String, String, String> record(String submissionId, String traceId) {
        return StreamRecords.string(
                        Map.of(
                                JudgeStreams.FIELD_SUBMISSION_ID,
                                submissionId,
                                JudgeStreams.FIELD_TRACE_ID,
                                traceId))
                .withStreamKey(JudgeStreams.STREAM)
                .withId(RecordId.of("1-0"));
    }
}
