package com.ojjudge.api.controller;

import com.ojjudge.api.config.OpenApiConfig;
import com.ojjudge.api.dto.AdminUserItemResponse;
import com.ojjudge.api.dto.UpdateUserStatusRequest;
import com.ojjudge.api.service.AdminUserService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户分页与启用 / 禁用。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Admin User")
@SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    @Operation(summary = "用户分页")
    public Result<PageResult<AdminUserItemResponse>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status) {
        return Result.ok(adminUserService.list(page, pageSize, keyword, status));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "启用或禁用用户")
    public Result<Void> updateStatus(
            @PathVariable Long id, @RequestBody UpdateUserStatusRequest request) {
        String status = request == null ? null : request.getStatus();
        adminUserService.updateStatus(id, status);
        return Result.ok();
    }
}
