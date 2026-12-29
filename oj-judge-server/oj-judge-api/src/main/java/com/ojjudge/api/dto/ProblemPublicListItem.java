package com.ojjudge.api.dto;

import java.util.List;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 公开题目列表项。{@code acceptRate} 在 P1 固定为 0。
 *
 * @author jacobzp
 */
public record ProblemPublicListItem(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String difficulty,
        List<String> tags,
        int acceptRate,
        Integer submitCount,
        Integer acceptCount) {}
