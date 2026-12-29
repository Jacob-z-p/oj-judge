package com.ojjudge.api.security;

/**
 * 放入 {@code SecurityContext} 的当前登录用户。不含密码哈希。
 *
 * @author jacobzp
 */
public class AuthUser {

    private final Long id;
    private final String username;
    private final String role;
    private final String status;

    public AuthUser(Long id, String username, String role, String status) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public String getStatus() {
        return status;
    }
}
