package com.ojjudge.sandbox.controller;

import com.ojjudge.sandbox.api.SandboxHealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * P0 存活探测接口。本阶段不实现 Docker 执行。
 *
 * @author jacobzp
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public SandboxHealthResponse health() {
        return SandboxHealthResponse.up();
    }
}
