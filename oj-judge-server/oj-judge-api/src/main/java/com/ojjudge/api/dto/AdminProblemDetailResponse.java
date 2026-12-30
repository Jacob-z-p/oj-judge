package com.ojjudge.api.dto;

import java.time.LocalDateTime;
import java.util.List;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 管理端题目详情。含参考说明与全部用例。
 *
 * @author jacobzp
 */
public record AdminProblemDetailResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String slug,
        String difficulty,
        List<String> tags,
        String statementMd,
        String inputDesc,
        String outputDesc,
        List<ProblemSampleResponse> samples,
        String answerMd,
        Integer timeLimitMs,
        Integer memoryLimitKb,
        List<String> languages,
        String status,
        Integer submitCount,
        Integer acceptCount,
        double acceptRate,
        @JsonSerialize(using = ToStringSerializer.class) Long createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<AdminProblemCaseResponse> cases) {}
