package com.ojjudge.api.controller;

import com.ojjudge.api.dto.AdminProblemDetailResponse;
import com.ojjudge.api.dto.AdminProblemListItem;
import com.ojjudge.api.dto.ProblemCasesSaveRequest;
import com.ojjudge.api.dto.ProblemIdResponse;
import com.ojjudge.api.dto.ProblemUpsertRequest;
import com.ojjudge.api.security.CurrentUser;
import com.ojjudge.api.service.AdminProblemService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端题目接口。鉴权由 B2 过滤链负责；本控制器只读取当前管理员并执行业务。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/admin/problems")
@Tag(name = "AdminProblem")
@SecurityRequirement(name = "bearer-jwt")
public class AdminProblemController {

    private final AdminProblemService adminProblemService;

    public AdminProblemController(AdminProblemService adminProblemService) {
        this.adminProblemService = adminProblemService;
    }

    /**
     * 管理端题目分页查询
     * @param page page
     * @param pageSize pageSize
     * @param keyword 关键词
     * @param difficulty 难度
     * @param status 状态
     * @return Result<PageResult<AdminProblemListItem>>
     */
    @GetMapping
    @Operation(summary = "管理端题目分页")
    public Result<PageResult<AdminProblemListItem>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String status) {
        CurrentUser.require();
        return Result.ok(
                adminProblemService.listAdmin(page, pageSize, keyword, difficulty, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "管理端题目详情")
    public Result<AdminProblemDetailResponse> detail(@PathVariable long id) {
        CurrentUser.require();
        return Result.ok(adminProblemService.getAdminDetail(id));
    }

    @PostMapping
    @Operation(summary = "创建题目")
    public Result<ProblemIdResponse> create(@Valid @RequestBody ProblemUpsertRequest request) {
        long createdBy = CurrentUser.require().getId();
        return Result.ok(adminProblemService.create(request, createdBy));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新题目")
    public Result<Void> update(
            @PathVariable long id, @Valid @RequestBody ProblemUpsertRequest request) {
        CurrentUser.require();
        adminProblemService.update(id, request);
        return Result.ok();
    }

    @PutMapping("/{id}/cases")
    @Operation(summary = "覆盖保存用例")
    public Result<Void> saveCases(
            @PathVariable long id, @Valid @RequestBody ProblemCasesSaveRequest request) {
        CurrentUser.require();
        adminProblemService.saveCases(id, request);
        return Result.ok();
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "发布题目")
    public Result<Void> publish(@PathVariable long id) {
        CurrentUser.require();
        adminProblemService.publish(id);
        return Result.ok();
    }

    @PostMapping("/{id}/archive")
    @Operation(summary = "下架题目")
    public Result<Void> archive(@PathVariable long id) {
        CurrentUser.require();
        adminProblemService.archive(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "逻辑删除题目")
    public Result<Void> delete(@PathVariable long id) {
        CurrentUser.require();
        adminProblemService.delete(id);
        return Result.ok();
    }
}
