package com.ojjudge.api.dto;

/**
 * 修改个人资料。若请求出现 {@code username} 则拒绝。
 *
 * @author jacobzp
 */
public class UpdateProfileRequest {

    private String nickname;
    private String bio;
    private String username;

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
