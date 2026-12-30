package com.ojjudge.sandbox.security;

import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.sandbox.config.SandboxInternalProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 拦截 {@code /internal/**}，在解析请求体之前校验 {@code X-Internal-Token}。
 *
 * @author jacobzp
 */
public class InternalTokenFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Internal-Token";

    private final SandboxInternalProperties internalProperties;

    public InternalTokenFilter(SandboxInternalProperties internalProperties) {
        this.internalProperties = internalProperties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith("/internal/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!tokenMatches(request.getHeader(HEADER_NAME))) {
            writeUnauthorized(response);
            return;
        }
        filterChain.doFilter(request, response);
    }

    boolean tokenMatches(String provided) {
        if (provided == null) {
            provided = "";
        }
        byte[] expected = sha256(internalProperties.getToken());
        byte[] actual = sha256(provided);
        return MessageDigest.isEqual(expected, actual);
    }

    private static byte[] sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private static void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(ErrorCode.UNAUTHORIZED.getHttpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body =
                "{\"code\":"
                        + ErrorCode.UNAUTHORIZED.getCode()
                        + ",\"message\":\""
                        + ErrorCode.UNAUTHORIZED.getMessage()
                        + "\",\"data\":null}";
        response.getWriter().write(body);
    }
}
