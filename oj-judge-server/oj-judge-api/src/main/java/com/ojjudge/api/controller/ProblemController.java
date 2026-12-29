package com.ojjudge.api.controller;

import com.ojjudge.api.dto.ProblemPublicDetailResponse;
import com.ojjudge.api.dto.ProblemPublicListItem;
import com.ojjudge.api.service.ProblemService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.api.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开题目列表与详情。无需登录。未发布题目对普通用户表现为不存在。
 *
 * @author jacobzp
 */
@RestController
@RequestMapping("/api/problems")
@Tag(name = "Problem")
public class ProblemController {

    private final ProblemService problemService;

    public ProblemController(ProblemService problemService) {
        this.problemService = problemService;
    }

    @GetMapping
    @Operation(summary = "公开题目分页")
    public Result<PageResult<ProblemPublicListItem>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String difficulty) {
        return Result.ok(problemService.listPublic(page, pageSize, keyword, tag, difficulty));
    }

    @GetMapping("/{id}")
    @Operation(summary = "公开题目详情")
    public Result<ProblemPublicDetailResponse> detail(@PathVariable long id) {
        return Result.ok(problemService.getPublicDetail(id));
    }
}
