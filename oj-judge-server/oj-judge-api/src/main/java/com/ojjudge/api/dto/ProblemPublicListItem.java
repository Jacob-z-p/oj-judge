package com.ojjudge.api.dto;

import java.util.List;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 公开题目列表项。{@code acceptRate} 为 0 到 1 的真实通过率。
 *
 * @author jacobzp
 */
public record ProblemPublicListItem(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String difficulty,
        List<String> tags,
        double acceptRate,
        Integer submitCount,
        Integer acceptCount) {}
