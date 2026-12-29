package com.ojjudge.api.controller;

import com.ojjudge.api.config.OpenApiConfig;
import com.ojjudge.api.dto.ChangePasswordRequest;
import com.ojjudge.api.dto.PublicProfileResponse;
import com.ojjudge.api.dto.UpdateProfileRequest;
import com.ojjudge.api.dto.UserProfileResponse;
import com.ojjudge.api.service.UserService;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户资料接口：公开资料、修改资料、修改密码。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "User")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}/profile")
    @Operation(summary = "公开资料")
    public Result<PublicProfileResponse> profile(@PathVariable Long id) {
        return Result.ok(userService.publicProfile(id));
    }

    @PatchMapping("/me")
    @Operation(summary = "修改个人资料")
    @SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
    public Result<UserProfileResponse> updateMe(@RequestBody UpdateProfileRequest request) {
        return Result.ok(userService.updateMe(request));
    }

    @PostMapping("/me/password")
    @Operation(summary = "修改密码")
    @SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
    public Result<Void> changePassword(@RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return Result.ok();
    }
}
