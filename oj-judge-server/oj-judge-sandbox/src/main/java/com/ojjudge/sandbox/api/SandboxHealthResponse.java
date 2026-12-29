package com.ojjudge.sandbox.api;

/**
 * P0 健康检查载荷。刻意不包在 {@code Result} 中，以便 Compose 与宿主机探测直接读取 JSON 根上的 {@code status}。
 *
 * @param status 进程存活状态，P0 固定为 {@code UP}
 * @param service 固定服务名 {@code oj-judge-sandbox}
 * @param docker Docker Engine 探测结果；P0 为 {@code NOT_CHECKED}
 * @author jacobzp
 */
public record SandboxHealthResponse(String status, String service, String docker) {

    public static final String STATUS_UP = "UP";
    public static final String SERVICE_NAME = "oj-judge-sandbox";
    public static final String DOCKER_NOT_CHECKED = "NOT_CHECKED";

    public static SandboxHealthResponse up() {
        return new SandboxHealthResponse(STATUS_UP, SERVICE_NAME, DOCKER_NOT_CHECKED);
    }
}
