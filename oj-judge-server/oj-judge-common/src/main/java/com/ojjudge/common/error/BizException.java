package com.ojjudge.common.error;

/** Business exception carrying an {@link ErrorCode} and an optional override message. */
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
