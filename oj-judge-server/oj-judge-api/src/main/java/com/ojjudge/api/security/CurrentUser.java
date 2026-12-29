package com.ojjudge.api.security;

import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 从 {@code SecurityContext} 读取当前用户。Controller 不直接解析 JWT。
 *
 * @author jacobzp
 */
public final class CurrentUser {

    private CurrentUser() {}

    /** 返回当前登录用户；未登录时抛出 {@code 40100}。 */
    public static AuthUser require() {
        AuthUser user = find();
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    /** 返回当前登录用户；未登录时返回 {@code null}。 */
    public static AuthUser find() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof AuthUser authUser)) {
            return null;
        }
        return authUser;
    }
}
