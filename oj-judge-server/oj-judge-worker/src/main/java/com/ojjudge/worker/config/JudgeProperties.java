package com.ojjudge.worker.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 判题并发、重试、租约与补偿投递参数。
 *
 * @author jacobzp
 */
@ConfigurationProperties(prefix = "judge")
public class JudgeProperties {

    /** 为 false 时不启动消费循环和恢复任务。 */
    private boolean enabled = true;

    /** 同时判题数，取值 1 到 16。 */
    private int concurrency = 2;

    /** 最多重试次数。默认 2，即最多执行 3 次。 */
    private int maxRetries = 2;

    /** 第 n 次重试的延迟。项数不足时沿用最后一项。 */
    private List<Duration> retryBackoff =
            new ArrayList<>(List.of(Duration.ofSeconds(2), Duration.ofSeconds(5)));

    /** JUDGING 租约时长。 */
    private Duration lease = Duration.ofSeconds(240);

    /** PENDING 补偿投递把 {@code dispatch_at} 再次推迟的秒数。 */
    private Duration redispatchAfter = Duration.ofSeconds(60);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getConcurrency() {
        return concurrency;
    }

    public void setConcurrency(int concurrency) {
        this.concurrency = concurrency;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public List<Duration> getRetryBackoff() {
        return retryBackoff;
    }

    public void setRetryBackoff(List<Duration> retryBackoff) {
        this.retryBackoff = retryBackoff;
    }

    public Duration getLease() {
        return lease;
    }

    public void setLease(Duration lease) {
        this.lease = lease;
    }

    public Duration getRedispatchAfter() {
        return redispatchAfter;
    }

    public void setRedispatchAfter(Duration redispatchAfter) {
        this.redispatchAfter = redispatchAfter;
    }
}
