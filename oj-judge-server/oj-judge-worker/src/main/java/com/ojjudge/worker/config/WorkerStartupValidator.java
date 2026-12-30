package com.ojjudge.worker.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时校验内部令牌、并发和「读超时小于租约」。占位令牌只打 WARN。
 *
 * @author jacobzp
 */
@Component
public class WorkerStartupValidator implements InitializingBean, ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(WorkerStartupValidator.class);

    private final InternalProperties internalProperties;
    private final SandboxProperties sandboxProperties;
    private final JudgeProperties judgeProperties;

    public WorkerStartupValidator(
            InternalProperties internalProperties,
            SandboxProperties sandboxProperties,
            JudgeProperties judgeProperties) {
        this.internalProperties = internalProperties;
        this.sandboxProperties = sandboxProperties;
        this.judgeProperties = judgeProperties;
    }

    @Override
    public void afterPropertiesSet() {
        if (internalProperties.isBlank()) {
            throw new IllegalStateException("INTERNAL_TOKEN must not be blank");
        }
        int concurrency = judgeProperties.getConcurrency();
        if (concurrency < 1 || concurrency > 16) {
            throw new IllegalStateException("JUDGE_CONCURRENCY must be between 1 and 16");
        }
        if (judgeProperties.getMaxRetries() < 0) {
            throw new IllegalStateException("JUDGE_MAX_RETRIES must not be negative");
        }
        if (judgeProperties.getRetryBackoff() == null
                || judgeProperties.getRetryBackoff().isEmpty()) {
            throw new IllegalStateException("judge.retry-backoff must not be empty");
        }
        if (sandboxProperties.getReadTimeout() == null
                || judgeProperties.getLease() == null
                || sandboxProperties.getReadTimeout().compareTo(judgeProperties.getLease()) >= 0) {
            throw new IllegalStateException(
                    "sandbox read timeout must be shorter than judge lease");
        }
        if (sandboxProperties.getBaseUrl() == null || sandboxProperties.getBaseUrl().isBlank()) {
            throw new IllegalStateException("SANDBOX_BASE_URL must not be blank");
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info(
                "Worker started, judgeEnabled={}, concurrency={}, sandbox={}",
                judgeProperties.isEnabled(),
                judgeProperties.getConcurrency(),
                sandboxProperties.getBaseUrl());
        if (internalProperties.usesDefaultToken()) {
            log.warn(
                    "INTERNAL_TOKEN is still the default placeholder; replace it before exposing the judge pipeline");
        }
        if (!judgeProperties.isEnabled()) {
            log.warn("Judge consumer is disabled by judge.enabled=false");
        }
    }
}
