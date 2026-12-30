package com.ojjudge.api.controller;

import com.ojjudge.api.config.OpenApiConfig;
import com.ojjudge.api.dto.AdminSubmissionListItem;
import com.ojjudge.api.security.CurrentUser;
import com.ojjudge.api.service.SubmissionService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端全站提交分页。详情复用 {@code GET /api/submissions/{id}}。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/admin/submissions")
@Tag(name = "Admin Submission")
@SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
public class AdminSubmissionController {

    private final SubmissionService submissionService;

    public AdminSubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @GetMapping
    @Operation(
            summary = "全站提交分页",
            description = "可按用户、题目、状态、语言、结论筛选。username 为精确匹配。统计只含 FINISHED 提交，SE / FAILED 不计入提交数。")
    public Result<PageResult<AdminSubmissionListItem>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String problemId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String verdict,
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String username) {
        CurrentUser.require();
        return Result.ok(
                submissionService.listAdmin(
                        page, pageSize, problemId, status, language, verdict, userId, username));
    }
}
