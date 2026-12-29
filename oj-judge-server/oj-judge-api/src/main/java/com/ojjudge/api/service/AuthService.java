package com.ojjudge.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ojjudge.api.dto.LoginRequest;
import com.ojjudge.api.dto.RegisterRequest;
import com.ojjudge.api.dto.RegisterResponse;
import com.ojjudge.api.dto.TokenResponse;
import com.ojjudge.api.dto.UserProfileResponse;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.AuthUser;
import com.ojjudge.api.security.CurrentUser;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.time.LocalDateTime;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 注册、登录、刷新、退出与当前用户。
 *
 * @author jacobzp
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenStore refreshTokenStore;

    public AuthService(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            RefreshTokenStore refreshTokenStore) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenStore = refreshTokenStore;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        AccountRules.requireUsername(request.getUsername());
        AccountRules.requirePassword(request.getPassword());
        String nickname =
                request.getNickname() == null || request.getNickname().isBlank()
                        ? request.getUsername()
                        : request.getNickname().trim();
        AccountRules.requireNickname(nickname);

        UserEntity existing =
                userMapper.selectOne(
                        new LambdaQueryWrapper<UserEntity>()
                                .eq(UserEntity::getUsername, request.getUsername()));
        if (existing != null) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }

        LocalDateTime now = LocalDateTime.now();
        UserEntity user = new UserEntity();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(nickname);
        user.setBio("");
        user.setRole(AccountRules.ROLE_USER);
        user.setStatus(AccountRules.STATUS_ACTIVE);
        user.setSolvedCount(0);
        user.setSubmitCount(0);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user.setDeleted(0);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }
        return new RegisterResponse(
                user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }

    public TokenResponse login(LoginRequest request) {
        if (request == null
                || request.getUsername() == null
                || request.getUsername().isBlank()
                || request.getPassword() == null
                || request.getPassword().isBlank()) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        UserEntity user =
                userMapper.selectOne(
                        new LambdaQueryWrapper<UserEntity>()
                                .eq(UserEntity::getUsername, request.getUsername()));
        if (user == null
                || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        if (AccountRules.STATUS_BANNED.equals(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_BANNED);
        }
        return issueTokens(user);
    }

    public TokenResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        Long userId = refreshTokenStore.findUserId(refreshToken);
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            refreshTokenStore.delete(refreshToken);
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (AccountRules.STATUS_BANNED.equals(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_BANNED);
        }
        refreshTokenStore.delete(refreshToken);
        return issueTokens(user);
    }

    public void logout(String refreshToken) {
        CurrentUser.require();
        refreshTokenStore.delete(refreshToken);
    }

    public UserProfileResponse me() {
        AuthUser current = CurrentUser.require();
        UserEntity user = userMapper.selectById(current.getId());
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return UserViews.toProfile(user);
    }

    TokenResponse issueTokens(UserEntity user) {
        String accessToken = jwtTokenService.issueAccessToken(user);
        String refreshToken = refreshTokenStore.generateToken();
        refreshTokenStore.save(refreshToken, user.getId());
        return new TokenResponse(
                accessToken,
                refreshToken,
                jwtTokenService.getAccessTtlSeconds(),
                UserViews.toProfile(user));
    }
}
