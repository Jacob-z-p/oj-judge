package com.ojjudge.api.service;

import com.ojjudge.api.dto.ChangePasswordRequest;
import com.ojjudge.api.dto.PublicProfileResponse;
import com.ojjudge.api.dto.UpdateProfileRequest;
import com.ojjudge.api.dto.UserProfileResponse;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.CurrentUser;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.time.LocalDateTime;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 公开资料、修改资料与修改密码。
 *
 * @author jacobzp
 */
@Service
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public PublicProfileResponse publicProfile(Long id) {
        UserEntity user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return UserViews.toPublicProfile(user);
    }

    @Transactional
    public UserProfileResponse updateMe(UpdateProfileRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        if (request.getUsername() != null) {
            throw new BizException(ErrorCode.BAD_REQUEST, "用户名不可修改");
        }
        UserEntity user = requireCurrentUser();
        if (request.getNickname() != null) {
            String nickname = request.getNickname().trim();
            AccountRules.requireNickname(nickname);
            user.setNickname(nickname);
        }
        if (request.getBio() != null) {
            AccountRules.requireBio(request.getBio());
            user.setBio(request.getBio());
        }
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return UserViews.toProfile(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        AccountRules.requirePassword(request.getNewPassword());
        UserEntity user = requireCurrentUser();
        if (request.getOldPassword() == null
                || !passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "原密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    private UserEntity requireCurrentUser() {
        UserEntity user = userMapper.selectById(CurrentUser.require().getId());
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }
}
