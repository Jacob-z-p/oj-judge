package com.ojjudge.common.error;

/**
 * 携带 {@link ErrorCode} 以及可选覆盖文案的业务异常。
 *
 * @author jacobzp
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(resolveMessage(errorCode, message));
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message, Throwable cause) {
        super(resolveMessage(errorCode, message), cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public int getCode() {
        return errorCode.getCode();
    }

    private static String resolveMessage(ErrorCode errorCode, String message) {
        return message == null || message.isBlank() ? errorCode.getMessage() : message;
    }
}
