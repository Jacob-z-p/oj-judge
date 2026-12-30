package com.ojjudge.sandbox.exec;

/**
 * {@code oj-runner} 输出的一行 JSON。
 *
 * @author jacobzp
 */
public record RunnerStats(
        Long cpuMs,
        Long wallMs,
        Long maxRssKb,
        Integer exitCode,
        Integer signal,
        Boolean timeout,
        Boolean oom,
        Boolean outputExceeded,
        Boolean pidsExceeded) {

    public long cpuMsOrZero() {
        return cpuMs == null ? 0L : cpuMs;
    }

    public long maxRssKbOrZero() {
        return maxRssKb == null ? 0L : maxRssKb;
    }

    public int exitCodeOrZero() {
        return exitCode == null ? 0 : exitCode;
    }

    public boolean timeoutOrFalse() {
        return Boolean.TRUE.equals(timeout);
    }

    public boolean oomOrFalse() {
        return Boolean.TRUE.equals(oom);
    }

    public boolean outputExceededOrFalse() {
        return Boolean.TRUE.equals(outputExceeded);
    }

    public boolean pidsExceededOrFalse() {
        return Boolean.TRUE.equals(pidsExceeded);
    }
}
