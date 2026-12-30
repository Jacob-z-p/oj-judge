package com.ojjudge.sandbox.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 内部调用凭证。{@code INTERNAL_TOKEN} 空白时拒绝启动。
 *
 * @author jacobzp
 */
@ConfigurationProperties(prefix = "internal")
public class SandboxInternalProperties {

    public static final String LEGACY_PLACEHOLDER = "CHANGE_ME_IN_ENV";
    public static final String DEV_PLACEHOLDER = "dev_internal_token_change_me";

    /** 请求头 {@code X-Internal-Token} 期望携带的共享密钥。 */
    private String token = DEV_PLACEHOLDER;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public boolean isBlank() {
        return token == null || token.isBlank();
    }

    public boolean usesDefaultToken() {
        return isBlank() || LEGACY_PLACEHOLDER.equals(token) || DEV_PLACEHOLDER.equals(token);
    }
}
