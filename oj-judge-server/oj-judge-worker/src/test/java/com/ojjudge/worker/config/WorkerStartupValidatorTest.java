package com.ojjudge.worker.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/**
 * 启动校验：空白令牌、并发范围、读超时必须小于租约。
 *
 * @author jacobzp
 */
class WorkerStartupValidatorTest {

    @Test
    void rejectsBlankTokenAndInvalidConcurrency() {
        InternalProperties internal = new InternalProperties();
        internal.setToken(" ");
        WorkerStartupValidator validator =
                new WorkerStartupValidator(
                        internal, new SandboxProperties(), new JudgeProperties());
        assertThrows(IllegalStateException.class, validator::afterPropertiesSet);

        internal.setToken("real-token");
        JudgeProperties judge = new JudgeProperties();
        judge.setConcurrency(0);
        WorkerStartupValidator badConcurrency =
                new WorkerStartupValidator(internal, new SandboxProperties(), judge);
        assertThrows(IllegalStateException.class, badConcurrency::afterPropertiesSet);
    }

    @Test
    void rejectsReadTimeoutNotShorterThanLease() {
        InternalProperties internal = new InternalProperties();
        internal.setToken("real-token");
        SandboxProperties sandbox = new SandboxProperties();
        sandbox.setReadTimeout(Duration.ofSeconds(240));
        WorkerStartupValidator validator =
                new WorkerStartupValidator(internal, sandbox, new JudgeProperties());
        assertThrows(IllegalStateException.class, validator::afterPropertiesSet);
    }

    @Test
    void acceptsDefaultTimeouts() {
        InternalProperties internal = new InternalProperties();
        internal.setToken("real-token");
        WorkerStartupValidator validator =
                new WorkerStartupValidator(
                        internal, new SandboxProperties(), new JudgeProperties());
        assertDoesNotThrow(validator::afterPropertiesSet);
    }
}
