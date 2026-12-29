package com.ojjudge.api.service;

import com.ojjudge.api.dto.AdminUserItemResponse;
import com.ojjudge.api.dto.PublicProfileResponse;
import com.ojjudge.api.dto.UserProfileResponse;
import com.ojjudge.api.entity.UserEntity;

/**
 * 用户实体到接口响应的映射。不输出密码哈希。
 *
 * @author jacobzp
 */
public final class UserViews {

    private UserViews() {}

    public static UserProfileResponse toProfile(UserEntity user) {
        UserProfileResponse response = new UserProfileResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setNickname(user.getNickname());
        response.setBio(user.getBio() == null ? "" : user.getBio());
        response.setRole(user.getRole());
        response.setStatus(user.getStatus());
        response.setSolvedCount(user.getSolvedCount() == null ? 0 : user.getSolvedCount());
        response.setSubmitCount(user.getSubmitCount() == null ? 0 : user.getSubmitCount());
        return response;
    }

    public static PublicProfileResponse toPublicProfile(UserEntity user) {
        PublicProfileResponse response = new PublicProfileResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setNickname(user.getNickname());
        response.setBio(user.getBio() == null ? "" : user.getBio());
        response.setSolvedCount(user.getSolvedCount() == null ? 0 : user.getSolvedCount());
        response.setSubmitCount(user.getSubmitCount() == null ? 0 : user.getSubmitCount());
        return response;
    }

    public static AdminUserItemResponse toAdminItem(UserEntity user) {
        AdminUserItemResponse response = new AdminUserItemResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setNickname(user.getNickname());
        response.setRole(user.getRole());
        response.setStatus(user.getStatus());
        response.setSolvedCount(user.getSolvedCount() == null ? 0 : user.getSolvedCount());
        response.setSubmitCount(user.getSubmitCount() == null ? 0 : user.getSubmitCount());
        response.setCreatedAt(user.getCreatedAt());
        return response;
    }
}
