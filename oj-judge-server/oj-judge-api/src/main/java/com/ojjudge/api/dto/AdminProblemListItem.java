package com.ojjudge.api.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端题目列表项。含状态与更新时间，不展开用例。
 *
 * @author jacobzp
 */
public record AdminProblemListItem(
    Long id,
    String title,
    String slug,
    String difficulty,
    List<String> tags,
    String status,
    Integer submitCount,
    Integer acceptCount,
    Long createdBy,
    LocalDateTime createdAt,
    LocalDateTime updatedAt) {}
