package com.ojjudge.api.dto;

/**
 * 登录或刷新成功载荷。
 *
 * @author jacobzp
 */
public class TokenResponse {

    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private UserProfileResponse user;

    public TokenResponse() {}

    public TokenResponse(
            String accessToken, String refreshToken, long expiresIn, UserProfileResponse user) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
    }

    public UserProfileResponse getUser() {
        return user;
    }

    public void setUser(UserProfileResponse user) {
        this.user = user;
    }
}
