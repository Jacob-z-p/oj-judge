package com.ojjudge.sandbox.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 记录 P0 骨架状态；当预留的内部令牌仍为默认值时打印警告。
 *
 * @author jacobzp
 */
@Component
public class SandboxStartupLogger implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SandboxStartupLogger.class);

    private final SandboxInternalProperties internalProperties;

    public SandboxStartupLogger(SandboxInternalProperties internalProperties) {
        this.internalProperties = internalProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Sandbox skeleton started, docker execution not enabled");
        if (internalProperties.usesDefaultToken()) {
            log.warn(
                    "INTERNAL_TOKEN is blank or still the default placeholder; P0 does not enforce it, replace before P2 /internal/execute");
        }
    }
}
