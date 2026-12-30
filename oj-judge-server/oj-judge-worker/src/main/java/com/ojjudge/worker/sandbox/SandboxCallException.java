package com.ojjudge.worker.sandbox;

/**
 * 调用沙箱失败。{@code retryable=false} 时直接把提交标为 {@code FAILED}。
 *
 * @author jacobzp
 */
public class SandboxCallException extends RuntimeException {

    private final boolean retryable;
    private final String reason;

    public SandboxCallException(boolean retryable, String reason, String message) {
        super(message);
        this.retryable = retryable;
        this.reason = reason;
    }

    public SandboxCallException(boolean retryable, String reason, String message, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
        this.reason = reason;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public String getReason() {
        return reason;
    }
}
