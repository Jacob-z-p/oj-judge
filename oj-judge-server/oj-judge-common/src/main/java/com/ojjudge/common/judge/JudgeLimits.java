package com.ojjudge.common.judge;

/**
 * 提交、用例与沙箱协议共用的大小和范围上限。长度均按 UTF-8 字节计算。
 *
 * @author jacobzp
 */
public final class JudgeLimits {

    /** 源代码最大字节数，64KB。 */
    public static final int CODE_MAX_BYTES = 65536;

    /** 单条用例输入或期望输出最大字节数，8MB。 */
    public static final int CASE_IO_MAX_BYTES = 8 * 1024 * 1024;

    /** 一道题全部用例输入与期望输出合计最大字节数，32MB。 */
    public static final int CASES_TOTAL_MAX_BYTES = 32 * 1024 * 1024;

    /** 单次执行最少用例数。 */
    public static final int MIN_CASES = 1;

    /** 单次执行最多用例数。 */
    public static final int MAX_CASES = 50;

    /** 题目时间限制下限，毫秒。 */
    public static final int TIME_LIMIT_MS_MIN = 100;

    /** 题目时间限制上限，毫秒。 */
    public static final int TIME_LIMIT_MS_MAX = 15000;

    /** 题目内存限制下限，KB。 */
    public static final int MEMORY_LIMIT_KB_MIN = 16384;

    /** 题目内存限制上限，KB。 */
    public static final int MEMORY_LIMIT_KB_MAX = 1048576;

    /** {@code outputLimitBytes} 缺省值，16MB。 */
    public static final int OUTPUT_LIMIT_BYTES_DEFAULT = 16 * 1024 * 1024;

    /** {@code outputLimitBytes} 最小值。 */
    public static final int OUTPUT_LIMIT_BYTES_MIN = 1;

    /** {@code outputLimitBytes} 最大值。 */
    public static final int OUTPUT_LIMIT_BYTES_MAX = 16777216;

    /** 编译信息最大字符数。 */
    public static final int COMPILE_MESSAGE_MAX_CHARS = 4096;

    /** 沙箱返回的 stderr 最大字节数。 */
    public static final int STDERR_MAX_BYTES = 4096;

    /** 同一次执行累计 stdout 上限，64MB。 */
    public static final int STDOUT_TOTAL_MAX_BYTES = 64 * 1024 * 1024;

    /** 提交错误摘要最大字符数，对应 {@code submission.message}。 */
    public static final int SUBMISSION_MESSAGE_MAX_CHARS = 512;

    /** 沙箱请求中 {@code submissionId} 的最短位数。 */
    public static final int SUBMISSION_ID_MIN_DIGITS = 1;

    /** 沙箱请求中 {@code submissionId} 的最长位数。 */
    public static final int SUBMISSION_ID_MAX_DIGITS = 32;

    /** 提交落库后补偿投递的等待秒数。 */
    public static final int DISPATCH_DELAY_SECONDS = 60;

    private JudgeLimits() {}
}
