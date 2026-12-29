package com.ojjudge.sandbox;

import com.ojjudge.sandbox.config.SandboxInternalProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(SandboxInternalProperties.class)
public class OjJudgeSandboxApplication {

  public static void main(String[] args) {
    SpringApplication.run(OjJudgeSandboxApplication.class, args);
  }
}
