package com.ojjudge.sandbox.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 预留的内部调用凭证。P0 绑定 {@code INTERNAL_TOKEN}，但不做校验，因为 {@code POST /internal/execute} 不在本阶段范围内。
 *
 * @author jacobzp
 */
@ConfigurationProperties(prefix = "internal")
public class SandboxInternalProperties {

    public static final String DEFAULT_TOKEN = "CHANGE_ME_IN_ENV";

    /** 后续请求头 {@code X-Internal-Token} 期望携带的共享密钥。 */
    private String token = DEFAULT_TOKEN;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public boolean usesDefaultToken() {
        return token == null || token.isBlank() || DEFAULT_TOKEN.equals(token);
    }
}
