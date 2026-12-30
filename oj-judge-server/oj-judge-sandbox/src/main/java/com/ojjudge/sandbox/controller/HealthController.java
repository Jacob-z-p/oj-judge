package com.ojjudge.sandbox.controller;

import com.ojjudge.sandbox.api.SandboxHealthResponse;
import com.ojjudge.sandbox.docker.DockerProbe;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 存活探测。{@code status} 固定 {@code UP}，Docker 故障不影响进程健康判定。
 *
 * @author jacobzp
 */
@RestController
public class HealthController {

    private final DockerProbe dockerProbe;

    public HealthController(DockerProbe dockerProbe) {
        this.dockerProbe = dockerProbe;
    }

    @GetMapping("/health")
    public SandboxHealthResponse health() {
        return SandboxHealthResponse.of(dockerProbe.probe());
    }
}
