package com.ojjudge.api.service;

import com.ojjudge.common.judge.JudgeStreams;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 向判题 Stream 投递提交。失败只记 WARN，由 Worker 按 {@code dispatch_at} 补偿。
 *
 * @author jacobzp
 */
@Service
public class JudgeQueueProducer {

    private static final Logger log = LoggerFactory.getLogger(JudgeQueueProducer.class);

    private final StringRedisTemplate redisTemplate;

    public JudgeQueueProducer(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 写入 {@code submissionId} 与 {@code traceId}。失败时不抛给调用方。
     *
     * @param submissionId 提交 ID
     * @param traceId 当前请求的 TraceId
     */
    public void enqueue(long submissionId, String traceId) {
        try {
            redisTemplate
                    .opsForStream()
                    .add(
                            JudgeStreams.STREAM,
                            Map.of(
                                    JudgeStreams.FIELD_SUBMISSION_ID,
                                    String.valueOf(submissionId),
                                    JudgeStreams.FIELD_TRACE_ID,
                                    traceId == null ? "" : traceId));
            log.info("Enqueued submission id={}", submissionId);
        } catch (RuntimeException ex) {
            log.warn("Failed to enqueue submission id={}", submissionId, ex);
        }
    }
}
