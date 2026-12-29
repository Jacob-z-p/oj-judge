package com.ojjudge.api.controller;

import com.ojjudge.api.config.OpenApiConfig;
import com.ojjudge.api.dto.LoginRequest;
import com.ojjudge.api.dto.LogoutRequest;
import com.ojjudge.api.dto.RefreshRequest;
import com.ojjudge.api.dto.RegisterRequest;
import com.ojjudge.api.dto.RegisterResponse;
import com.ojjudge.api.dto.TokenResponse;
import com.ojjudge.api.dto.UserProfileResponse;
import com.ojjudge.api.service.AuthService;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口：注册、登录、刷新、退出、当前用户。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "注册")
    public Result<RegisterResponse> register(@RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "登录")
    public Result<TokenResponse> login(@RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "刷新令牌")
    public Result<TokenResponse> refresh(@RequestBody RefreshRequest request) {
        String refreshToken = request == null ? null : request.getRefreshToken();
        return Result.ok(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录")
    @SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
    public Result<Void> logout(@RequestBody(required = false) LogoutRequest request) {
        String refreshToken = request == null ? null : request.getRefreshToken();
        authService.logout(refreshToken);
        return Result.ok();
    }

    @GetMapping("/me")
    @Operation(summary = "当前用户")
    @SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
    public Result<UserProfileResponse> me() {
        return Result.ok(authService.me());
    }
}
