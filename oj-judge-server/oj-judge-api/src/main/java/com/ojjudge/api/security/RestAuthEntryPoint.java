package com.ojjudge.api.security;

import com.ojjudge.common.error.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * 未登录或令牌无效时返回 HTTP 401 与 {@code 40100} 信封。
 *
 * @author jacobzp
 */
@Component
public class RestAuthEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException {
        SecurityResponseWriter.write(request, response, ErrorCode.UNAUTHORIZED);
    }
}
