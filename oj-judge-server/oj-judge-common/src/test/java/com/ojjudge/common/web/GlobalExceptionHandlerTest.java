package com.ojjudge.common.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.ojjudge.common.api.Result;
import com.ojjudge.common.error.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 无法解析的 JSON 和类型不匹配参数映射为 400，且不回显原始内容。
 *
 * @author jacobzp
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void unreadableJsonReturnsBadRequestWithoutEcho() {
        HttpInputMessage input =
                new MockHttpInputMessage("{\"code\":\"SECRET_PAYLOAD\"".getBytes());
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException("JSON parse error: SECRET_PAYLOAD", input);

        ResponseEntity<Result<Void>> response = handler.handleUnreadable(ex);

        assertEquals(400, response.getStatusCode().value());
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), response.getBody().getCode());
        assertEquals(ErrorCode.BAD_REQUEST.getMessage(), response.getBody().getMessage());
        assertNull(response.getBody().getData());
        assertFalse(response.getBody().getMessage().contains("SECRET_PAYLOAD"));
    }

    @Test
    void typeMismatchReturnsBadRequestWithoutEcho() {
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException(
                        "SECRET_ID",
                        Long.class,
                        "id",
                        null,
                        new NumberFormatException("SECRET_ID"));

        ResponseEntity<Result<Void>> response = handler.handleTypeMismatch(ex);

        assertEquals(400, response.getStatusCode().value());
        assertEquals(ErrorCode.BAD_REQUEST.getCode(), response.getBody().getCode());
        assertEquals(ErrorCode.BAD_REQUEST.getMessage(), response.getBody().getMessage());
        assertFalse(String.valueOf(response.getBody().getMessage()).contains("SECRET_ID"));
    }
}
