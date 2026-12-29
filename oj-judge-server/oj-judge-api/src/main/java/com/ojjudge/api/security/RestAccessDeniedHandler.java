package com.ojjudge.api.security;

import com.ojjudge.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * 已登录但角色不足时返回 HTTP 403 与 {@code 40300} 信封。
 *
 * @author jacobzp
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException {
        SecurityResponseWriter.write(request, response, ErrorCode.FORBIDDEN);
    }
}
