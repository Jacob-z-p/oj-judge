package com.ojjudge.api.security;

import com.ojjudge.common.api.Result;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.web.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.MediaType;

/**
 * 向客户端写出统一 {@link Result} 信封。供过滤器和 Security 入口使用，避免返回默认 HTML。
 *
 * @author jacobzp
 */
public final class SecurityResponseWriter {

    private SecurityResponseWriter() {}

    public static void write(
            HttpServletRequest request, HttpServletResponse response, ErrorCode errorCode)
            throws IOException {
        write(request, response, errorCode, errorCode.getMessage());
    }

    public static void write(
            HttpServletRequest request,
            HttpServletResponse response,
            ErrorCode errorCode,
            String message)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        ensureTraceId(request, response);
        response.setStatus(errorCode.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Result<Void> body = Result.fail(errorCode, message);
        String json =
                "{\"code\":"
                        + body.getCode()
                        + ",\"message\":\""
                        + escape(body.getMessage())
                        + "\",\"data\":null}";
        response.getWriter().write(json);
    }

    private static void ensureTraceId(HttpServletRequest request, HttpServletResponse response) {
        String existing = response.getHeader(TraceIdFilter.HEADER_NAME);
        if (existing != null && !existing.isBlank()) {
            return;
        }
        String inbound = request.getHeader(TraceIdFilter.HEADER_NAME);
        String traceId =
                inbound == null || inbound.isBlank()
                        ? UUID.randomUUID().toString().replace("-", "")
                        : inbound.trim();
        response.setHeader(TraceIdFilter.HEADER_NAME, traceId);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
