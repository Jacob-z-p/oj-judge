package com.ojjudge.api.dto;

import java.util.List;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 公开题目详情。从类型上排除 {@code answerMd}、{@code status}、{@code createdBy} 和隐藏用例。
 *
 * @author jacobzp
 */
public record ProblemPublicDetailResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String slug,
        String difficulty,
        List<String> tags,
        String statementMd,
        String inputDesc,
        String outputDesc,
        List<ProblemSampleResponse> samples,
        Integer timeLimitMs,
        Integer memoryLimitKb,
        List<String> languages,
        double acceptRate,
        Integer submitCount,
        Integer acceptCount) {}
