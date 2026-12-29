package com.ojjudge.sandbox.api;

/**
 * P0 health payload. Intentionally not wrapped in {@code Result} so Compose and host probes can
 * read {@code status} at the JSON root.
 *
 * @param status process liveness, P0 always {@code UP}
 * @param service fixed service name {@code oj-judge-sandbox}
 * @param docker Docker Engine probe result; P0 is {@code NOT_CHECKED}
 */
public record SandboxHealthResponse(String status, String service, String docker) {

  public static final String STATUS_UP = "UP";
  public static final String SERVICE_NAME = "oj-judge-sandbox";
  public static final String DOCKER_NOT_CHECKED = "NOT_CHECKED";

  public static SandboxHealthResponse up() {
    return new SandboxHealthResponse(STATUS_UP, SERVICE_NAME, DOCKER_NOT_CHECKED);
  }
}
