package com.ojjudge.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** P0 Worker process: thin Web + Actuator. Does not consume the judge queue. */
@SpringBootApplication
public class OjJudgeWorkerApplication {

  public static void main(String[] args) {
    SpringApplication.run(OjJudgeWorkerApplication.class, args);
  }
}
