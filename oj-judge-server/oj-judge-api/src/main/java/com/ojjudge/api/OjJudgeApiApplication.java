package com.ojjudge.api;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API 进程启动入口。扫描 {@code com.ojjudge.api.mapper} 下的 Mapper。
 *
 * @author jacobzp
 */
@SpringBootApplication
@MapperScan("com.ojjudge.api.mapper")
public class OjJudgeApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(OjJudgeApiApplication.class, args);
  }
}
