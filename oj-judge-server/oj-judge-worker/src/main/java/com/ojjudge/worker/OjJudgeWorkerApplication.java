package com.ojjudge.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * P0 Worker 进程：精简 Web 与 Actuator。不消费判题队列。
 *
 * @author jacobzp
 */
@SpringBootApplication
public class OjJudgeWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(OjJudgeWorkerApplication.class, args);
    }
}
