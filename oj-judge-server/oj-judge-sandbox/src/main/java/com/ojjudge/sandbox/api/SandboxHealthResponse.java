package com.ojjudge.sandbox.api;

/**
 * 健康检查载荷。不包在 {@code Result} 中，以便 Compose 与宿主机探测直接读取 JSON 根上的 {@code status}。
 *
 * @param status 进程存活状态，固定为 {@code UP}
 * @param service 固定服务名 {@code oj-judge-sandbox}
 * @param docker Docker Engine 探测结果：{@code UP} / {@code IMAGE_MISSING} / {@code DOWN}
 * @author jacobzp
 */
public record SandboxHealthResponse(String status, String service, String docker) {

    public static final String STATUS_UP = "UP";
    public static final String SERVICE_NAME = "oj-judge-sandbox";
    public static final String DOCKER_UP = "UP";
    public static final String DOCKER_IMAGE_MISSING = "IMAGE_MISSING";
    public static final String DOCKER_DOWN = "DOWN";

    public static SandboxHealthResponse of(String docker) {
        return new SandboxHealthResponse(STATUS_UP, SERVICE_NAME, docker);
    }
}
