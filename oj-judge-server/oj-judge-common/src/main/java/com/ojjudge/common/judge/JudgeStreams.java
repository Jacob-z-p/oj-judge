package com.ojjudge.common.judge;

/**
 * Redis Stream 队列约定。消息字段一律使用字符串。
 *
 * @author jacobzp
 */
public final class JudgeStreams {

    /** 判题任务 Stream。 */
    public static final String STREAM = "oj:judge:stream";

    /** Worker 消费组。 */
    public static final String GROUP = "oj-judge-workers";

    /** 死信 Stream。 */
    public static final String DLQ = "oj:judge:dlq";

    /** 消息字段：提交 ID。 */
    public static final String FIELD_SUBMISSION_ID = "submissionId";

    /** 消息字段：链路追踪 ID。 */
    public static final String FIELD_TRACE_ID = "traceId";

    /** 死信字段：失败原因。 */
    public static final String FIELD_REASON = "reason";

    /** 死信字段：已重试次数。 */
    public static final String FIELD_RETRY_COUNT = "retryCount";

    /** 死信字段：失败时间。 */
    public static final String FIELD_FAILED_AT = "failedAt";

    /** 死信 Stream 近似最大长度。 */
    public static final int DLQ_MAX_LEN = 10000;

    private JudgeStreams() {}
}
