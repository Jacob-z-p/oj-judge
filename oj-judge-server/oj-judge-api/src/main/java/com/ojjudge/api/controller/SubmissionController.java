package com.ojjudge.api.controller;

import com.ojjudge.api.config.OpenApiConfig;
import com.ojjudge.api.dto.SubmissionCreateRequest;
import com.ojjudge.api.dto.SubmissionCreateResponse;
import com.ojjudge.api.dto.SubmissionDetailResponse;
import com.ojjudge.api.dto.SubmissionListItem;
import com.ojjudge.api.security.CurrentUser;
import com.ojjudge.api.service.SubmissionService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 提交创建、本人列表与详情。鉴权由现有过滤链完成。详情按 {@code access} 裁剪字段。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/submissions")
@Tag(name = "Submission")
@SecurityRequirement(name = OpenApiConfig.BEARER_JWT)
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping
    @Operation(summary = "提交代码", description = "校验通过后立即返回 submissionId 与 PENDING，判题异步进行。")
    public Result<SubmissionCreateResponse> create(@RequestBody SubmissionCreateRequest request) {
        return Result.ok(submissionService.create(CurrentUser.require(), request));
    }

    @GetMapping
    @Operation(summary = "我的提交", description = "只返回当前用户的提交，管理员调用时也一样。")
    public Result<PageResult<SubmissionListItem>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String problemId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String verdict) {
        return Result.ok(
                submissionService.listMine(
                        CurrentUser.require(),
                        page,
                        pageSize,
                        problemId,
                        status,
                        language,
                        verdict));
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "提交详情",
            description =
                    "access 为 PUBLIC / OWNER / ADMIN。他人看不到 code、message、compileMessage；本人看不到"
                            + " failedCaseSeq、retryCount、judgeInfo。题目下架或删除后他人访问返回 404。")
    public Result<SubmissionDetailResponse> detail(@PathVariable long id) {
        return Result.ok(submissionService.getDetail(CurrentUser.require(), id));
    }
}
