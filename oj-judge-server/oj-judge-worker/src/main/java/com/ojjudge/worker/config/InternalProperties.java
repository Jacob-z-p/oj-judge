package com.ojjudge.worker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Worker 调用沙箱使用的内部凭证。
 *
 * @author jacobzp
 */
@ConfigurationProperties(prefix = "internal")
public class InternalProperties {

    static final String LEGACY_PLACEHOLDER = "CHANGE_ME_IN_ENV";
    static final String DEV_PLACEHOLDER = "dev_internal_token_change_me";

    /** 请求头 {@code X-Internal-Token} 携带的共享密钥。 */
    private String token = DEV_PLACEHOLDER;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    /** 空白令牌不允许启动。 */
    public boolean isBlank() {
        return token == null || token.isBlank();
    }

    /** 仍为开发占位值时只告警，不阻止启动。 */
    public boolean usesDefaultToken() {
        return LEGACY_PLACEHOLDER.equals(token) || DEV_PLACEHOLDER.equals(token);
    }
}
