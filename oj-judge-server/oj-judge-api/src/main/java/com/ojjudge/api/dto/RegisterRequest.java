package com.ojjudge.api.dto;

/**
 * 注册请求。{@code nickname} 可选，缺省等于用户名。
 *
 * @author jacobzp
 */
public class RegisterRequest {

    private String username;
    private String password;
    private String nickname;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }
}
