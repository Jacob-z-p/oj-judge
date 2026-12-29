package com.ojjudge.common.error;

/**
 * 基线第 7.10 节的完整错误码表。HTTP 状态码为建议映射。
 *
 * @author jacobzp
 */
public enum ErrorCode {
    SUCCESS(0, "成功", 200),
    BAD_REQUEST(40000, "参数错误", 400),
    UNAUTHORIZED(40100, "未登录或令牌无效", 401),
    LOGIN_FAILED(40101, "用户名或密码错误", 401),
    FORBIDDEN(40300, "无权限", 403),
    ACCOUNT_BANNED(40301, "账号已禁用", 403),
    NOT_FOUND(40400, "资源不存在", 404),
    USERNAME_EXISTS(40900, "用户名已存在", 409),
    RATE_LIMIT(42900, "提交过于频繁", 429),
    INTERNAL_ERROR(50000, "系统错误", 500),
    JUDGE_UNAVAILABLE(50010, "判题服务暂不可用", 503);

    private final int code;
    private final String message;
    private final int httpStatus;

    ErrorCode(int code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public static ErrorCode fromCode(int code) {
        for (ErrorCode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return INTERNAL_ERROR;
    }
}
