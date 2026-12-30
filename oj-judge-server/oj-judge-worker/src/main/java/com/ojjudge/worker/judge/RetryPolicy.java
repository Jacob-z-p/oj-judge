package com.ojjudge.worker.judge;

import com.ojjudge.worker.config.JudgeProperties;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 重试次数与退避时间。超过配置次数后进入最终失败。
 *
 * @author jacobzp
 */
@Component
public class RetryPolicy {

    private final JudgeProperties judgeProperties;

    public RetryPolicy(JudgeProperties judgeProperties) {
        this.judgeProperties = judgeProperties;
    }

    /**
     * 当前已重试次数是否还允许再安排一次重试。
     *
     * @param retryCount 库中已重试次数
     * @return 还可以重试时为 {@code true}
     */
    public boolean canRetry(int retryCount) {
        return retryCount < judgeProperties.getMaxRetries();
    }

    /**
     * 下一次重试的延迟秒数。{@code nextRetryCount} 从 1 起；超出退避列表时沿用最后一项。
     *
     * @param nextRetryCount 即将写入的 {@code retry_count}
     * @return 延迟秒数，至少 1
     */
    public int backoffSeconds(int nextRetryCount) {
        List<Duration> backoff = judgeProperties.getRetryBackoff();
        int index = Math.max(0, nextRetryCount - 1);
        if (index >= backoff.size()) {
            index = backoff.size() - 1;
        }
        long seconds = backoff.get(index).toSeconds();
        return (int) Math.max(1L, seconds);
    }
}
