package com.ojjudge.worker.queue;

import com.ojjudge.worker.config.JudgeProperties;
import com.ojjudge.worker.judge.JudgeService;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

/**
 * 用信号量限制并发。分发线程和恢复任务都必须先拿到许可，再把任务交给执行线程池。
 *
 * @author jacobzp
 */
@Component
public class JudgeTaskDispatcher {

    private static final Logger log = LoggerFactory.getLogger(JudgeTaskDispatcher.class);

    private final JudgeProperties judgeProperties;
    private final JudgeService judgeService;
    private final JudgeStreamGateway streamGateway;
    private final Semaphore permits;
    private final ExecutorService executor;

    public JudgeTaskDispatcher(
            JudgeProperties judgeProperties,
            JudgeService judgeService,
            JudgeStreamGateway streamGateway) {
        this.judgeProperties = judgeProperties;
        this.judgeService = judgeService;
        this.streamGateway = streamGateway;
        this.permits = new Semaphore(judgeProperties.getConcurrency());
        this.executor =
                Executors.newFixedThreadPool(
                        judgeProperties.getConcurrency(),
                        runnable -> {
                            Thread thread = new Thread(runnable);
                            thread.setName("judge-exec-" + thread.threadId());
                            thread.setDaemon(false);
                            return thread;
                        });
    }

    /**
     * 阻塞获取一个执行许可。
     *
     * @throws InterruptedException 停机中断
     */
    public void acquire() throws InterruptedException {
        permits.acquire();
    }

    /** 尝试获取许可，恢复任务在没有空闲并发时跳过本轮。 */
    public boolean tryAcquire() {
        return permits.tryAcquire();
    }

    /** 归还许可。 */
    public void release() {
        permits.release();
    }

    /**
     * 在已持有许可的前提下异步执行。任务结束后归还许可。
     *
     * @param record 消息
     */
    public void executeHeld(MapRecord<String, String, String> record) {
        executor.execute(() -> {
            try {
                boolean ack = judgeService.handle(record);
                if (ack) {
                    streamGateway.acknowledgeAndDelete(record.getId().getValue());
                }
            } catch (RuntimeException ex) {
                log.error("Unhandled error while judging message id={}", record.getId(), ex);
            } finally {
                permits.release();
            }
        });
    }

    /** 停机时最多等待 30 秒让在途任务完成。 */
    @PreDestroy
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                log.warn(
                        "Judge executor did not finish within 30 seconds, remaining work relies on lease recovery");
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }

    boolean isEnabled() {
        return judgeProperties.isEnabled();
    }
}
