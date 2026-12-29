package com.ojjudge.common.api;

import com.ojjudge.common.error.ErrorCode;

/**
 * 统一 API 响应信封。{@code code == 0} 表示成功。
 *
 * @param <T> 载荷类型
 * @author jacobzp
 */
public class Result<T> {

    public static final String OK_MESSAGE = "ok";

    private int code;
    private String message;
    private T data;

    public Result() {}

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), OK_MESSAGE, data);
    }

    public static Result<Void> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }

    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        String resolved = message == null || message.isBlank() ? errorCode.getMessage() : message;
        return fail(errorCode.getCode(), resolved);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
