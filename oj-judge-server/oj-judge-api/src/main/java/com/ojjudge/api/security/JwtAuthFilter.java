package com.ojjudge.api.security;

import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.common.error.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 解析 Bearer access token，每次请求查库确认用户仍有效。无效令牌不在此处写响应。
 *
 * <p>本类不注册为 Servlet Filter Bean，只加入 Security 过滤链，避免重复执行。
 *
 * @author jacobzp
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    static final String STATUS_BANNED = "banned";

    private final JwtDecoder jwtDecoder;
    private final UserMapper userMapper;

    public JwtAuthFilter(JwtDecoder jwtDecoder, UserMapper userMapper) {
        this.jwtDecoder = jwtDecoder;
        this.userMapper = userMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = resolveBearer(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (token != null) {
            try {
                Jwt jwt = jwtDecoder.decode(token);
                Long userId = parseUserId(jwt.getSubject());
                if (userId != null) {
                    UserEntity user = userMapper.selectById(userId);
                    if (user != null) {
                        if (STATUS_BANNED.equals(user.getStatus())) {
                            SecurityResponseWriter.write(
                                    request, response, ErrorCode.ACCOUNT_BANNED);
                            return;
                        }
                        AuthUser principal =
                                new AuthUser(
                                        user.getId(),
                                        user.getUsername(),
                                        user.getRole(),
                                        user.getStatus());
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        principal,
                                        null,
                                        List.of(
                                                new SimpleGrantedAuthority(
                                                        "ROLE_" + user.getRole())));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    }
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                // 无效 token 按未登录处理；公开接口继续匿名访问。
            }
        }
        filterChain.doFilter(request, response);
    }

    static String resolveBearer(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        if (header.length() < 8 || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        String token = header.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private static Long parseUserId(String subject) {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        return Long.parseLong(subject);
    }
}
