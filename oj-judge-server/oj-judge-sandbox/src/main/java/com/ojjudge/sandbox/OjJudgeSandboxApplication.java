package com.ojjudge.sandbox;

import com.ojjudge.sandbox.config.SandboxInternalProperties;
import com.ojjudge.sandbox.config.SandboxProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Sandbox 进程启动入口。启用内部凭证、沙箱参数与残留清理调度。
 *
 * @author jacobzp
 */
@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({SandboxInternalProperties.class, SandboxProperties.class})
public class OjJudgeSandboxApplication {

    public static void main(String[] args) {
        SpringApplication.run(OjJudgeSandboxApplication.class, args);
    }
}
