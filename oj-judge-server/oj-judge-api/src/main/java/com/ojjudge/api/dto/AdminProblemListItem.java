package com.ojjudge.api.dto;

import java.time.LocalDateTime;
import java.util.List;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 管理端题目列表项。含状态与更新时间，不展开用例。
 *
 * @author jacobzp
 */
public record AdminProblemListItem(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String slug,
        String difficulty,
        List<String> tags,
        String status,
        Integer submitCount,
        Integer acceptCount,
        @JsonSerialize(using = ToStringSerializer.class) Long createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {}
