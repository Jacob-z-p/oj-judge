package com.ojjudge.common.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/**
 * {@link ErrorCode} 与 {@link BizException} 的单元测试。
 *
 * @author jacobzp
 */
class ErrorCodeTest {

    @Test
    void completeBaselineTableAndBizExceptionOverride() {
        assertEquals(11, ErrorCode.values().length);
        assertEquals(0, ErrorCode.SUCCESS.getCode());
        assertEquals(40000, ErrorCode.BAD_REQUEST.getCode());
        assertEquals(40100, ErrorCode.UNAUTHORIZED.getCode());
        assertEquals(40101, ErrorCode.LOGIN_FAILED.getCode());
        assertEquals(40300, ErrorCode.FORBIDDEN.getCode());
        assertEquals(40301, ErrorCode.ACCOUNT_BANNED.getCode());
        assertEquals(40400, ErrorCode.NOT_FOUND.getCode());
        assertEquals(40900, ErrorCode.USERNAME_EXISTS.getCode());
        assertEquals(42900, ErrorCode.RATE_LIMIT.getCode());
        assertEquals(50000, ErrorCode.INTERNAL_ERROR.getCode());
        assertEquals(50010, ErrorCode.JUDGE_UNAVAILABLE.getCode());

        assertEquals(200, ErrorCode.SUCCESS.getHttpStatus());
        assertEquals(400, ErrorCode.BAD_REQUEST.getHttpStatus());
        assertEquals(401, ErrorCode.UNAUTHORIZED.getHttpStatus());
        assertEquals(403, ErrorCode.FORBIDDEN.getHttpStatus());
        assertEquals(404, ErrorCode.NOT_FOUND.getHttpStatus());
        assertEquals(409, ErrorCode.USERNAME_EXISTS.getHttpStatus());
        assertEquals(429, ErrorCode.RATE_LIMIT.getHttpStatus());
        assertEquals(500, ErrorCode.INTERNAL_ERROR.getHttpStatus());
        assertEquals(503, ErrorCode.JUDGE_UNAVAILABLE.getHttpStatus());

        assertSame(ErrorCode.NOT_FOUND, ErrorCode.fromCode(40400));
        assertSame(ErrorCode.INTERNAL_ERROR, ErrorCode.fromCode(12345));

        BizException defaultMessage = new BizException(ErrorCode.NOT_FOUND);
        assertEquals(ErrorCode.NOT_FOUND, defaultMessage.getErrorCode());
        assertEquals("资源不存在", defaultMessage.getMessage());

        BizException override = new BizException(ErrorCode.BAD_REQUEST, "参数错误: language 不能为空");
        assertEquals(40000, override.getCode());
        assertEquals("参数错误: language 不能为空", override.getMessage());
    }
}
