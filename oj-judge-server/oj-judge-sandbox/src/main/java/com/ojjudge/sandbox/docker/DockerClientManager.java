package com.ojjudge.sandbox.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.transport.DockerHttpClient;
import com.github.dockerjava.zerodep.ZerodepDockerHttpClient;
import com.ojjudge.sandbox.config.SandboxProperties;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 延迟创建 Docker 客户端。Engine 暂时不可用时不阻止进程启动。
 *
 * @author jacobzp
 */
@Component
public class DockerClientManager {

    private static final Logger log = LoggerFactory.getLogger(DockerClientManager.class);

    private final SandboxProperties properties;
    private final Object lock = new Object();
    private DockerClient client;
    private DockerHttpClient httpClient;

    public DockerClientManager(SandboxProperties properties) {
        this.properties = properties;
    }

    public DockerClient client() {
        synchronized (lock) {
            if (client == null) {
                client = createClient();
            }
            return client;
        }
    }

    public void reset() {
        synchronized (lock) {
            closeQuietly();
            client = null;
            httpClient = null;
        }
    }

    private DockerClient createClient() {
        DefaultDockerClientConfig config =
                DefaultDockerClientConfig.createDefaultConfigBuilder()
                        .withApiVersion(properties.getDockerApiVersion())
                        .build();
        httpClient =
                new ZerodepDockerHttpClient.Builder()
                        .dockerHost(config.getDockerHost())
                        .sslConfig(config.getSSLConfig())
                        .maxConnections(32)
                        .connectionTimeout(Duration.ofSeconds(5))
                        .responseTimeout(Duration.ofSeconds(120))
                        .build();
        log.info("Docker client initialized, host={}", config.getDockerHost());
        return DockerClientImpl.getInstance(config, httpClient);
    }

    private void closeQuietly() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ex) {
                log.debug("Failed to close Docker client: {}", ex.toString());
            }
        } else if (httpClient != null) {
            try {
                httpClient.close();
            } catch (Exception ex) {
                log.debug("Failed to close Docker HTTP client: {}", ex.toString());
            }
        }
    }
}
