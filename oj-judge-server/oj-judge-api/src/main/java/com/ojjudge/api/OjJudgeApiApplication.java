package com.ojjudge.api;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.ojjudge.api.mapper")
public class OjJudgeApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(OjJudgeApiApplication.class, args);
  }
}
