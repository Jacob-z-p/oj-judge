package com.ojjudge.worker.queue;

import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.worker.config.JudgeProperties;
import com.ojjudge.worker.judge.JudgeService;
import com.ojjudge.worker.repo.ExpiredLease;
import com.ojjudge.worker.repo.SubmissionRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 补偿投递、租约回收和未确认消息接管。多 Worker 同时执行是安全的。
 *
 * @author jacobzp
 */
@Component
@ConditionalOnProperty(name = "judge.enabled", havingValue = "true", matchIfMissing = true)
public class JudgeRecoveryJob {

    private static final Logger log = LoggerFactory.getLogger(JudgeRecoveryJob.class);

    private final JudgeProperties judgeProperties;
    private final SubmissionRepository submissionRepository;
    private final JudgeStreamGateway streamGateway;
    private final JudgeService judgeService;
    private final JudgeTaskDispatcher dispatcher;
    private final JudgeStreamConsumer consumer;

    public JudgeRecoveryJob(
            JudgeProperties judgeProperties,
            SubmissionRepository submissionRepository,
            JudgeStreamGateway streamGateway,
            JudgeService judgeService,
            JudgeTaskDispatcher dispatcher,
            JudgeStreamConsumer consumer) {
        this.judgeProperties = judgeProperties;
        this.submissionRepository = submissionRepository;
        this.streamGateway = streamGateway;
        this.judgeService = judgeService;
        this.dispatcher = dispatcher;
        this.consumer = consumer;
    }

    /** 把到期仍为 PENDING 的提交重新写入 Stream。 */
    @Scheduled(fixedDelay = 1000)
    public void redispatchDuePending() {
        if (!judgeProperties.isEnabled()) {
            return;
        }
        int delaySeconds = (int) Math.max(1L, judgeProperties.getRedispatchAfter().toSeconds());
        if (delaySeconds <= 0) {
            delaySeconds = JudgeLimits.DISPATCH_DELAY_SECONDS;
        }
        List<Long> due = submissionRepository.findDuePending(50);
        for (Long submissionId : due) {
            try {
                if (!submissionRepository.bumpDispatch(submissionId, delaySeconds)) {
                    continue;
                }
                String traceId = JudgeStreamGateway.newTraceId();
                streamGateway.enqueue(submissionId, traceId);
                log.info("Redispatched pending submission id={}", submissionId);
            } catch (RuntimeException ex) {
                log.warn("Failed to redispatch submission id={}", submissionId, ex);
            }
        }
    }

    /** 回收过期 JUDGING 租约，按重试策略回到 PENDING 或进入 FAILED。 */
    @Scheduled(fixedDelay = 15000)
    public void reclaimExpiredLeases() {
        if (!judgeProperties.isEnabled()) {
            return;
        }
        int leaseSeconds = (int) Math.max(1L, judgeProperties.getLease().toSeconds());
        List<ExpiredLease> expired = submissionRepository.findExpiredLeases(leaseSeconds, 50);
        for (ExpiredLease lease : expired) {
            try {
                log.info("Reclaim expired lease submissionId={}", lease.submissionId());
                judgeService.recoverExpiredLease(
                        lease.submissionId(), lease.leaseToken(), lease.retryCount());
            } catch (RuntimeException ex) {
                log.warn("Failed to reclaim lease submissionId={}", lease.submissionId(), ex);
            }
        }
    }

    /** 接管空闲超过租约的未确认消息，先获取并发许可再交给执行线程池。 */
    @Scheduled(fixedDelay = 30000)
    public void claimIdlePendingMessages() {
        if (!judgeProperties.isEnabled() || !consumer.isRunning()) {
            return;
        }
        List<PendingMessage> pending;
        try {
            pending = streamGateway.pendingIdle(judgeProperties.getLease(), 50);
        } catch (RuntimeException ex) {
            if (JudgeStreamGateway.isNoGroup(ex)) {
                streamGateway.ensureGroup();
                return;
            }
            log.warn("Failed to list idle pending messages", ex);
            return;
        }
        for (PendingMessage message : pending) {
            if (!dispatcher.tryAcquire()) {
                break;
            }
            boolean handedOff = false;
            try {
                List<MapRecord<String, String, String>> claimed =
                        streamGateway.claim(
                                consumer.consumerName(),
                                judgeProperties.getLease(),
                                message.getId());
                if (claimed.isEmpty()) {
                    continue;
                }
                dispatcher.executeHeld(claimed.get(0));
                handedOff = true;
            } catch (RuntimeException ex) {
                log.warn("Failed to claim pending message id={}", message.getId(), ex);
            } finally {
                if (!handedOff) {
                    dispatcher.release();
                }
            }
        }
    }
}
