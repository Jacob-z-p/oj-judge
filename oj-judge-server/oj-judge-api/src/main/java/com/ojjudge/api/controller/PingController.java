package com.ojjudge.api.controller;

import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康探测接口，返回统一信封中的服务名、激活配置与时间。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api")
@Tag(name = "System")
public class PingController {

    private final Environment environment;

    public PingController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/ping")
    @Operation(summary = "健康探测用 Ping")
    public Result<PingResponse> ping() {
        String[] profiles = environment.getActiveProfiles();
        String profile = profiles.length == 0 ? "api" : String.join(",", profiles);
        String time = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        return Result.ok(new PingResponse("oj-judge-api", profile, time));
    }
}
