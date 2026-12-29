package com.ojjudge.api.dto;

/**
 * 退出登录请求，携带当前 refresh token。
 *
 * @author jacobzp
 */
public class LogoutRequest {

    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
