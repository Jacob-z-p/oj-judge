package com.ojjudge.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 判题 Worker 进程：消费 Redis Stream，调用沙箱，回写结果与统计。
 *
 * @author jacobzp
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class OjJudgeWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(OjJudgeWorkerApplication.class, args);
    }
}
