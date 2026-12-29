package com.ojjudge.sandbox.controller;

import com.ojjudge.sandbox.api.SandboxHealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** P0 liveness endpoint. Docker execution is not implemented in this stage. */
@RestController
public class HealthController {

  @GetMapping("/health")
  public SandboxHealthResponse health() {
    return SandboxHealthResponse.up();
  }
}
