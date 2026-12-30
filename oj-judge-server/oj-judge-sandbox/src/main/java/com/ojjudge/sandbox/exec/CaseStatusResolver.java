package com.ojjudge.sandbox.exec;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.sandbox.CaseExecStatus;

/**
 * 将运行器结果映射为用例执行状态。顺序：TLE、MLE、OLE、RE、OK。
 *
 * @author jacobzp
 */
public final class CaseStatusResolver {

    private CaseStatusResolver() {}

    public static CaseExecStatus resolve(
            JudgeLanguage language,
            RunnerStats stats,
            int timeLimitMs,
            long memoryThresholdKb,
            String stderr) {
        if (stats.timeoutOrFalse() || stats.cpuMsOrZero() > timeLimitMs) {
            return CaseExecStatus.TLE;
        }
        if (stats.oomOrFalse()
                || stats.maxRssKbOrZero() > memoryThresholdKb
                || (stats.exitCodeOrZero() != 0 && LanguageSpec.memorySignal(language, stderr))) {
            return CaseExecStatus.MLE;
        }
        if (stats.outputExceededOrFalse()) {
            return CaseExecStatus.OLE;
        }
        if (stats.pidsExceededOrFalse() || stats.exitCodeOrZero() != 0) {
            return CaseExecStatus.RE;
        }
        return CaseExecStatus.OK;
    }

    public static int timeUsedMs(RunnerStats stats, CaseExecStatus status, int timeLimitMs) {
        long cpu = stats.cpuMsOrZero();
        if (status == CaseExecStatus.TLE && stats.timeoutOrFalse() && cpu < timeLimitMs) {
            return timeLimitMs;
        }
        if (status == CaseExecStatus.TLE) {
            return (int) Math.max(cpu, timeLimitMs);
        }
        return (int) Math.min(cpu, Integer.MAX_VALUE);
    }
}
