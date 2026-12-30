package com.ojjudge.worker.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 沙箱 HTTP 客户端地址与超时。读超时必须小于判题租约。
 *
 * @author jacobzp
 */
@ConfigurationProperties(prefix = "sandbox")
public class SandboxProperties {

    /** 沙箱根地址，不含路径。 */
    private String baseUrl = "http://localhost:8090";

    /** 连接超时。 */
    private Duration connectTimeout = Duration.ofSeconds(3);

    /** 读超时，默认 200 秒，须小于租约 240 秒。 */
    private Duration readTimeout = Duration.ofSeconds(200);

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }
}
