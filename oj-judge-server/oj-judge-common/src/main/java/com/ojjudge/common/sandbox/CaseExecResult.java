package com.ojjudge.common.sandbox;

/**
 * 单条用例的沙箱执行结果。只有 {@code OK} 时返回完整 {@code stdout}。{@code toString()} 不输出程序输出。
 *
 * @param seq 用例序号
 * @param status 执行状态
 * @param stdout 标准输出
 * @param stderr 标准错误，最多前 4KB
 * @param timeUsedMs 耗时，毫秒
 * @param memoryUsedKb 内存，KB
 * @param exitCode 退出码，被信号终止时为 {@code 128 + 信号值}
 * @author jacobzp
 */
public record CaseExecResult(
        Integer seq,
        CaseExecStatus status,
        String stdout,
        String stderr,
        Integer timeUsedMs,
        Integer memoryUsedKb,
        Integer exitCode) {

    @Override
    public String toString() {
        return "CaseExecResult[seq="
                + seq
                + ", status="
                + status
                + ", timeUsedMs="
                + timeUsedMs
                + ", memoryUsedKb="
                + memoryUsedKb
                + ", exitCode="
                + exitCode
                + "]";
    }
}
