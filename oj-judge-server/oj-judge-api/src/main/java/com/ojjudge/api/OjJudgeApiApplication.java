package com.ojjudge.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/**
 * API 进程启动入口。Mapper 扫描放在 {@code MybatisPlusConfig}，避免 {@code @WebMvcTest} 切片拉起无数据源的 Mapper。 关闭默认
 * {@code UserDetailsService}，避免打印 generated security password。
 *
 * @author jacobzp
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class OjJudgeApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(OjJudgeApiApplication.class, args);
    }
}
