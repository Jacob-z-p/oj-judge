package com.ojjudge.sandbox.docker;

import com.github.dockerjava.api.exception.NotFoundException;
import com.ojjudge.sandbox.api.SandboxHealthResponse;
import com.ojjudge.sandbox.config.SandboxProperties;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 探测 Docker Engine 与运行时镜像。结果缓存 5 秒，单次探测超时 2 秒。
 *
 * @author jacobzp
 */
@Component
public class DockerProbe {

    private static final Logger log = LoggerFactory.getLogger(DockerProbe.class);
    private static final Duration CACHE_TTL = Duration.ofSeconds(5);
    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(2);

    private final DockerClientManager clientManager;
    private final SandboxProperties properties;
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(runnable -> {
                Thread thread = new Thread(runnable, "sandbox-docker-probe");
                thread.setDaemon(true);
                return thread;
            });

    private volatile String cached = SandboxHealthResponse.DOCKER_DOWN;
    private volatile long cachedAtMs;

    public DockerProbe(DockerClientManager clientManager, SandboxProperties properties) {
        this.clientManager = clientManager;
        this.properties = properties;
    }

    public String probe() {
        long now = System.currentTimeMillis();
        if (now - cachedAtMs < CACHE_TTL.toMillis() && cachedAtMs > 0) {
            return cached;
        }
        String result = probeNow();
        cached = result;
        cachedAtMs = now;
        return result;
    }

    public boolean imageReady() {
        return SandboxHealthResponse.DOCKER_UP.equals(probe());
    }

    private String probeNow() {
        Future<String> future = executor.submit(this::doProbe);
        try {
            return future.get(PROBE_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception ex) {
            future.cancel(true);
            clientManager.reset();
            log.warn("Docker probe failed: {}", ex.toString());
            return SandboxHealthResponse.DOCKER_DOWN;
        }
    }

    private String doProbe() {
        try {
            clientManager.client().pingCmd().exec();
        } catch (Exception ex) {
            clientManager.reset();
            return SandboxHealthResponse.DOCKER_DOWN;
        }
        try {
            clientManager.client().inspectImageCmd(properties.getImage()).exec();
            return SandboxHealthResponse.DOCKER_UP;
        } catch (NotFoundException ex) {
            return SandboxHealthResponse.DOCKER_IMAGE_MISSING;
        } catch (Exception ex) {
            clientManager.reset();
            return SandboxHealthResponse.DOCKER_DOWN;
        }
    }
}
