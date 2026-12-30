package com.ojjudge.sandbox.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时校验内部令牌，并在仍使用开发占位值时打印警告。Docker 不可用时进程仍继续启动。
 *
 * @author jacobzp
 */
@Component
public class SandboxStartupLogger implements ApplicationRunner, InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(SandboxStartupLogger.class);

    private final SandboxInternalProperties internalProperties;
    private final SandboxProperties sandboxProperties;

    public SandboxStartupLogger(
            SandboxInternalProperties internalProperties, SandboxProperties sandboxProperties) {
        this.internalProperties = internalProperties;
        this.sandboxProperties = sandboxProperties;
    }

    @Override
    public void afterPropertiesSet() {
        if (internalProperties.isBlank()) {
            throw new IllegalStateException("INTERNAL_TOKEN must not be blank");
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info(
                "Sandbox started, runtime image={}, volume={}, instanceId={}",
                sandboxProperties.getImage(),
                sandboxProperties.getVolume(),
                sandboxProperties.getInstanceId());
        if (internalProperties.usesDefaultToken()) {
            log.warn(
                    "INTERNAL_TOKEN is still the default placeholder; replace it before exposing /internal/execute");
        }
    }
}
