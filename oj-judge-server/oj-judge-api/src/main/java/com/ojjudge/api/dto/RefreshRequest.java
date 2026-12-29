package com.ojjudge.api.dto;

/**
 * 刷新令牌请求。
 *
 * @author jacobzp
 */
public class RefreshRequest {

    private String refreshToken;

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
