package com.ojjudge.sandbox.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 沙箱执行参数。
 *
 * @author jacobzp
 */
@ConfigurationProperties(prefix = "sandbox")
public class SandboxProperties {

    private String image = "oj-judge/runtime:1.0";
    private String volume = "oj-judge-sandbox-work";
    private String instanceId = "default";
    private String dockerApiVersion = "1.45";
    private int concurrency = 2;
    private Duration acquireTimeout = Duration.ofSeconds(5);
    private Duration totalTimeout = Duration.ofSeconds(180);
    private Duration compileCpuLimit = Duration.ofSeconds(20);
    private Duration compileWallLimit = Duration.ofSeconds(30);
    private int compileMemoryMb = 768;

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public String getVolume() {
        return volume;
    }

    public void setVolume(String volume) {
        this.volume = volume;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(String instanceId) {
        this.instanceId = instanceId;
    }

    public String getDockerApiVersion() {
        return dockerApiVersion;
    }

    public void setDockerApiVersion(String dockerApiVersion) {
        this.dockerApiVersion = dockerApiVersion;
    }

    public int getConcurrency() {
        return concurrency;
    }

    public void setConcurrency(int concurrency) {
        this.concurrency = concurrency;
    }

    public Duration getAcquireTimeout() {
        return acquireTimeout;
    }

    public void setAcquireTimeout(Duration acquireTimeout) {
        this.acquireTimeout = acquireTimeout;
    }

    public Duration getTotalTimeout() {
        return totalTimeout;
    }

    public void setTotalTimeout(Duration totalTimeout) {
        this.totalTimeout = totalTimeout;
    }

    public Duration getCompileCpuLimit() {
        return compileCpuLimit;
    }

    public void setCompileCpuLimit(Duration compileCpuLimit) {
        this.compileCpuLimit = compileCpuLimit;
    }

    public Duration getCompileWallLimit() {
        return compileWallLimit;
    }

    public void setCompileWallLimit(Duration compileWallLimit) {
        this.compileWallLimit = compileWallLimit;
    }

    public int getCompileMemoryMb() {
        return compileMemoryMb;
    }

    public void setCompileMemoryMb(int compileMemoryMb) {
        this.compileMemoryMb = compileMemoryMb;
    }
}
