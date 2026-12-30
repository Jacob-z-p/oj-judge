package com.ojjudge.worker.queue;

import com.ojjudge.common.judge.JudgeStreams;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.data.redis.connection.stream.PendingMessages;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis Stream 读写封装。确认与删除分开调用，不使用依赖 Redis 8.2 的 {@code acknowledgeAndDelete}。
 *
 * @author jacobzp
 */
@Component
public class JudgeStreamGateway {

    private static final Logger log = LoggerFactory.getLogger(JudgeStreamGateway.class);

    private final StringRedisTemplate redisTemplate;

    public JudgeStreamGateway(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /** 创建消费组，已存在时忽略 {@code BUSYGROUP}。从 {@code 0} 开始以吃掉建组前的消息。 */
    public void ensureGroup() {
        try {
            redisTemplate
                    .<String, String>opsForStream()
                    .createGroup(JudgeStreams.STREAM, ReadOffset.from("0"), JudgeStreams.GROUP);
        } catch (RuntimeException ex) {
            if (!contains(ex, "BUSYGROUP")) {
                throw ex;
            }
        }
    }

    /**
     * 阻塞读取一条新消息。
     *
     * @param consumer 消费者名
     * @return 消息，没有时返回 {@code null}
     */
    public MapRecord<String, String, String> readOne(String consumer) {
        List<MapRecord<String, String, String>> records =
                redisTemplate
                        .<String, String>opsForStream()
                        .read(
                                Consumer.from(JudgeStreams.GROUP, consumer),
                                StreamReadOptions.empty().count(1).block(Duration.ofSeconds(2)),
                                StreamOffset.create(
                                        JudgeStreams.STREAM, ReadOffset.lastConsumed()));
        if (records == null || records.isEmpty()) {
            return null;
        }
        return records.get(0);
    }

    /**
     * 确认并删除消息。
     *
     * @param recordId 消息 ID
     */
    public void acknowledgeAndDelete(String recordId) {
        redisTemplate
                .<String, String>opsForStream()
                .acknowledge(JudgeStreams.STREAM, JudgeStreams.GROUP, recordId);
        redisTemplate.<String, String>opsForStream().delete(JudgeStreams.STREAM, recordId);
    }

    /**
     * 补偿投递或恢复时写入一条任务。
     *
     * @param submissionId 提交 ID
     * @param traceId 链路 ID
     */
    public void enqueue(long submissionId, String traceId) {
        redisTemplate
                .<String, String>opsForStream()
                .add(
                        JudgeStreams.STREAM,
                        Map.of(
                                JudgeStreams.FIELD_SUBMISSION_ID,
                                String.valueOf(submissionId),
                                JudgeStreams.FIELD_TRACE_ID,
                                traceId));
    }

    /**
     * 最终失败后写死信。失败只记日志。
     *
     * @param submissionId 提交 ID
     * @param reason 简短分类
     * @param retryCount 已重试次数
     */
    public void writeDeadLetter(long submissionId, String reason, int retryCount) {
        try {
            redisTemplate
                    .<String, String>opsForStream()
                    .add(
                            JudgeStreams.DLQ,
                            Map.of(
                                    JudgeStreams.FIELD_SUBMISSION_ID,
                                    String.valueOf(submissionId),
                                    JudgeStreams.FIELD_REASON,
                                    reason,
                                    JudgeStreams.FIELD_RETRY_COUNT,
                                    String.valueOf(retryCount),
                                    JudgeStreams.FIELD_FAILED_AT,
                                    Instant.now().toString()),
                            XAddOptions.trim(
                                    org.springframework.data.redis.connection.RedisStreamCommands
                                            .TrimOptions.maxLen(JudgeStreams.DLQ_MAX_LEN)
                                            .approximate()));
        } catch (RuntimeException ex) {
            log.warn(
                    "Failed to write dead letter submissionId={} reason={}",
                    submissionId,
                    reason,
                    ex);
        }
    }

    /**
     * 查出空闲超过租约的未确认消息。
     *
     * @param minIdle 最小空闲时间
     * @param count 最大条数
     * @return 待确认消息
     */
    public List<PendingMessage> pendingIdle(Duration minIdle, int count) {
        PendingMessages pending =
                redisTemplate
                        .<String, String>opsForStream()
                        .pending(
                                JudgeStreams.STREAM,
                                JudgeStreams.GROUP,
                                Range.unbounded(),
                                count,
                                minIdle);
        if (pending == null || pending.isEmpty()) {
            return List.of();
        }
        List<PendingMessage> result = new ArrayList<>();
        pending.forEach(result::add);
        return result;
    }

    /**
     * 把空闲消息的所有权转到当前消费者。
     *
     * @param consumer 当前消费者名
     * @param minIdle 最小空闲时间
     * @param recordId 消息 ID
     * @return 领取到的消息
     */
    public List<MapRecord<String, String, String>> claim(
            String consumer, Duration minIdle, RecordId recordId) {
        List<MapRecord<String, String, String>> claimed =
                redisTemplate
                        .<String, String>opsForStream()
                        .claim(
                                JudgeStreams.STREAM,
                                JudgeStreams.GROUP,
                                consumer,
                                minIdle,
                                recordId);
        return claimed == null ? List.of() : claimed;
    }

    /** 生成 32 位无横线 UUID。 */
    public static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    static boolean isNoGroup(Throwable error) {
        return contains(error, "NOGROUP");
    }

    private static boolean contains(Throwable error, String token) {
        Throwable current = error;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.contains(token)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
