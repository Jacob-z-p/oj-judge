package com.ojjudge.common.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.ojjudge.common.error.ErrorCode;
import org.junit.jupiter.api.Test;

/**
 * {@link Result} 工厂方法与统一信封的单元测试。
 *
 * @author jacobzp
 */
class ResultTest {

    @Test
    void okAndFailFactoriesUseUnifiedEnvelope() {
        Result<String> success = Result.ok("pong");
        assertEquals(0, success.getCode());
        assertEquals("ok", success.getMessage());
        assertEquals("pong", success.getData());

        Result<Void> emptySuccess = Result.ok();
        assertEquals(0, emptySuccess.getCode());
        assertEquals("ok", emptySuccess.getMessage());
        assertNull(emptySuccess.getData());

        Result<Void> byEnum = Result.fail(ErrorCode.BAD_REQUEST);
        assertEquals(40000, byEnum.getCode());
        assertEquals("参数错误", byEnum.getMessage());
        assertNull(byEnum.getData());

        Result<Void> byCode = Result.fail(40000, "参数错误: language 不能为空");
        assertEquals(40000, byCode.getCode());
        assertEquals("参数错误: language 不能为空", byCode.getMessage());
        assertNull(byCode.getData());
    }
}
