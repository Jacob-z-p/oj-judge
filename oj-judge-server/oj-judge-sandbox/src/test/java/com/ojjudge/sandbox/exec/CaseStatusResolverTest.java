package com.ojjudge.sandbox.exec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.sandbox.CaseExecStatus;
import org.junit.jupiter.api.Test;

/**
 * 运行器结果映射测试。
 *
 * @author jacobzp
 */
class CaseStatusResolverTest {

    @Test
    void mapsTimeoutToTle() {
        RunnerStats stats = stats(10, 1000, 0, true, false, false, false);
        assertEquals(
                CaseExecStatus.TLE,
                CaseStatusResolver.resolve(JudgeLanguage.cpp, stats, 1000, 262144, ""));
        assertEquals(1000, CaseStatusResolver.timeUsedMs(stats, CaseExecStatus.TLE, 1000));
    }

    @Test
    void mapsOomToMle() {
        RunnerStats stats = stats(10, 2048, 0, false, true, false, false);
        assertEquals(
                CaseExecStatus.MLE,
                CaseStatusResolver.resolve(JudgeLanguage.cpp, stats, 1000, 262144, ""));
    }

    @Test
    void mapsJavaHeapErrorToMle() {
        RunnerStats stats = stats(10, 2048, 1, false, false, false, false);
        assertEquals(
                CaseExecStatus.MLE,
                CaseStatusResolver.resolve(
                        JudgeLanguage.java,
                        stats,
                        1000,
                        262144 + 65536,
                        "java.lang.OutOfMemoryError: Java heap space"));
    }

    @Test
    void mapsJavaRuntimeExceptionToRe() {
        RunnerStats stats = stats(10, 36000, 1, false, false, false, false);
        assertEquals(
                CaseExecStatus.RE,
                CaseStatusResolver.resolve(
                        JudgeLanguage.java,
                        stats,
                        1000,
                        262144 + 65536,
                        "Exception in thread \"main\" java.lang.RuntimeException: boom"));
    }

    @Test
    void mapsJavaExitWithoutOomStderrToRe() {
        RunnerStats stats = stats(10, 36000, 3, false, false, false, false);
        assertEquals(
                CaseExecStatus.RE,
                CaseStatusResolver.resolve(JudgeLanguage.java, stats, 1000, 262144 + 65536, ""));
    }

    @Test
    void mapsOutputExceededToOle() {
        RunnerStats stats = stats(10, 2048, 0, false, false, true, false);
        assertEquals(
                CaseExecStatus.OLE,
                CaseStatusResolver.resolve(JudgeLanguage.cpp, stats, 1000, 262144, ""));
    }

    @Test
    void mapsNonZeroExitToRe() {
        RunnerStats stats = stats(10, 2048, 134, false, false, false, false);
        assertEquals(
                CaseExecStatus.RE,
                CaseStatusResolver.resolve(JudgeLanguage.cpp, stats, 1000, 262144, "abort"));
    }

    @Test
    void mapsSuccessToOk() {
        RunnerStats stats = stats(3, 1440, 0, false, false, false, false);
        assertEquals(
                CaseExecStatus.OK,
                CaseStatusResolver.resolve(JudgeLanguage.cpp, stats, 1000, 262144, ""));
    }

    private static RunnerStats stats(
            long cpuMs,
            long rss,
            int exitCode,
            boolean timeout,
            boolean oom,
            boolean outputExceeded,
            boolean pidsExceeded) {
        return new RunnerStats(
                cpuMs, cpuMs, rss, exitCode, 0, timeout, oom, outputExceeded, pidsExceeded);
    }
}
