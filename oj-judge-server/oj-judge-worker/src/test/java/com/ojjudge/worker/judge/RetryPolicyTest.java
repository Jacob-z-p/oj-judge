package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ojjudge.worker.config.JudgeProperties;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 重试次数与退避不足时沿用最后一项。
 *
 * @author jacobzp
 */
class RetryPolicyTest {

    @Test
    void defaultPolicyAllowsTwoRetries() {
        RetryPolicy policy = new RetryPolicy(new JudgeProperties());
        assertTrue(policy.canRetry(0));
        assertTrue(policy.canRetry(1));
        assertFalse(policy.canRetry(2));
        assertEquals(2, policy.backoffSeconds(1));
        assertEquals(5, policy.backoffSeconds(2));
        assertEquals(5, policy.backoffSeconds(3));
    }

    @Test
    void extraRetriesReuseLastBackoff() {
        JudgeProperties properties = new JudgeProperties();
        properties.setMaxRetries(4);
        properties.setRetryBackoff(List.of(Duration.ofSeconds(2), Duration.ofSeconds(5)));
        RetryPolicy policy = new RetryPolicy(properties);
        assertTrue(policy.canRetry(3));
        assertEquals(5, policy.backoffSeconds(4));
    }
}
