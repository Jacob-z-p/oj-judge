package com.ojjudge.worker.queue;

import com.ojjudge.worker.config.JudgeProperties;
import java.net.InetAddress;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

/**
 * 手写消费循环：有空闲许可才拉取，避免消息提前进入本进程的待确认列表。
 *
 * @author jacobzp
 */
@Component
public class JudgeStreamConsumer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(JudgeStreamConsumer.class);

    private final JudgeProperties judgeProperties;
    private final JudgeStreamGateway streamGateway;
    private final JudgeTaskDispatcher dispatcher;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final String consumerName;
    private Thread dispatcherThread;

    public JudgeStreamConsumer(
            JudgeProperties judgeProperties,
            JudgeStreamGateway streamGateway,
            JudgeTaskDispatcher dispatcher) {
        this.judgeProperties = judgeProperties;
        this.streamGateway = streamGateway;
        this.dispatcher = dispatcher;
        this.consumerName = buildConsumerName();
    }

    String consumerName() {
        return consumerName;
    }

    @Override
    public void start() {
        if (!judgeProperties.isEnabled()) {
            return;
        }
        if (!running.compareAndSet(false, true)) {
            return;
        }
        streamGateway.ensureGroup();
        dispatcherThread = new Thread(this::loop, "judge-dispatch");
        dispatcherThread.setDaemon(false);
        dispatcherThread.start();
        log.info("Judge consumer started name={}", consumerName);
    }

    @Override
    public void stop() {
        running.set(false);
        if (dispatcherThread != null) {
            dispatcherThread.interrupt();
            try {
                dispatcherThread.join(5_000L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        dispatcher.shutdown();
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    private void loop() {
        long backoffMs = 1_000L;
        boolean acquired = false;
        while (running.get()) {
            acquired = false;
            try {
                dispatcher.acquire();
                acquired = true;
                if (!running.get()) {
                    break;
                }
                MapRecord<String, String, String> record = streamGateway.readOne(consumerName);
                if (record == null) {
                    dispatcher.release();
                    acquired = false;
                    backoffMs = 1_000L;
                    continue;
                }
                dispatcher.executeHeld(record);
                acquired = false;
                backoffMs = 1_000L;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            } catch (RuntimeException ex) {
                if (acquired) {
                    dispatcher.release();
                    acquired = false;
                }
                if (!running.get()) {
                    break;
                }
                if (JudgeStreamGateway.isNoGroup(ex)) {
                    log.warn("Consumer group missing, recreate");
                    try {
                        streamGateway.ensureGroup();
                    } catch (RuntimeException recreateEx) {
                        log.warn("Failed to recreate consumer group", recreateEx);
                    }
                } else {
                    log.warn("Redis error in judge consume loop, backoffMs={}", backoffMs, ex);
                }
                sleepQuietly(backoffMs);
                backoffMs = Math.min(10_000L, backoffMs * 2);
            }
        }
        if (acquired) {
            dispatcher.release();
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static String buildConsumerName() {
        String host = "worker";
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception ignored) {
            // 主机名不可用时退回固定前缀
        }
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        return host + "-" + ProcessHandle.current().pid() + "-" + suffix;
    }
}
