package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.ojjudge.common.enums.Verdict;
import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.CompileResult;
import com.ojjudge.common.sandbox.ExecuteResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 判定顺序、短路和错误摘要。
 *
 * @author jacobzp
 */
class VerdictEvaluatorTest {

    @Test
    void compileFailureIsCeWithoutCaseStats() {
        ExecuteResponse response =
                new ExecuteResponse(new CompileResult(false, "error: expected ';'"), List.of());
        JudgeOutcome outcome = VerdictEvaluator.evaluate(1000, 262144, List.of("3\n"), response);
        assertEquals(Verdict.CE, outcome.verdict());
        assertNull(outcome.timeUsedMs());
        assertNull(outcome.memoryUsedKb());
        assertNull(outcome.failedCaseSeq());
        assertEquals("error: expected ';'", outcome.message());
        assertEquals(List.of(), outcome.judgeInfo().cases());
        assertEquals("error: expected ';'", outcome.judgeInfo().compileMessage());
    }

    @Test
    void matchingNormalizedOutputIsAc() {
        ExecuteResponse response =
                new ExecuteResponse(
                        new CompileResult(true, ""),
                        List.of(ok(1, "3  \n", 4, 1000), ok(2, "300\n\n", 5, 1100)));
        JudgeOutcome outcome =
                VerdictEvaluator.evaluate(1000, 262144, List.of("3\n", "300\n"), response);
        assertEquals(Verdict.AC, outcome.verdict());
        assertEquals(5, outcome.timeUsedMs());
        assertEquals(1100, outcome.memoryUsedKb());
        assertNull(outcome.failedCaseSeq());
        assertNull(outcome.message());
        assertEquals(2, outcome.judgeInfo().cases().size());
    }

    @Test
    void firstMismatchStopsAndRecordsFailedCase() {
        ExecuteResponse response =
                new ExecuteResponse(
                        new CompileResult(true, ""),
                        List.of(ok(1, "3\n", 3, 1000), ok(2, "0\n", 8, 1200)));
        JudgeOutcome outcome =
                VerdictEvaluator.evaluate(1000, 262144, List.of("3\n", "300\n"), response);
        assertEquals(Verdict.WA, outcome.verdict());
        assertEquals(2, outcome.failedCaseSeq());
        assertEquals("输出与期望不一致", outcome.message());
        assertEquals(8, outcome.timeUsedMs());
        assertEquals(2, outcome.judgeInfo().cases().size());
    }

    @Test
    void sandboxStatusMapsDirectlyAndKeepsExitCodeInReMessage() {
        ExecuteResponse tle =
                new ExecuteResponse(
                        new CompileResult(true, ""),
                        List.of(status(1, CaseExecStatus.TLE, 1000, 1000, 137)));
        assertEquals(
                Verdict.TLE,
                VerdictEvaluator.evaluate(1000, 262144, List.of("3\n"), tle).verdict());

        ExecuteResponse re =
                new ExecuteResponse(
                        new CompileResult(true, ""),
                        List.of(status(1, CaseExecStatus.RE, 2, 900, 134)));
        JudgeOutcome outcome = VerdictEvaluator.evaluate(1000, 262144, List.of("3\n"), re);
        assertEquals(Verdict.RE, outcome.verdict());
        assertEquals("运行时错误（退出码 134）", outcome.message());
    }

    private static CaseExecResult ok(int seq, String stdout, int time, int memory) {
        return new CaseExecResult(seq, CaseExecStatus.OK, stdout, "", time, memory, 0);
    }

    private static CaseExecResult status(
            int seq, CaseExecStatus status, int time, int memory, int exitCode) {
        return new CaseExecResult(seq, status, "", "", time, memory, exitCode);
    }
}
