package com.ojjudge.api.dto;

import java.util.List;

/**
 * 公开题目列表项。{@code acceptRate} 在 P1 固定为 0。
 *
 * @author jacobzp
 */
public record ProblemPublicListItem(
    Long id,
    String title,
    String difficulty,
    List<String> tags,
    int acceptRate,
    Integer submitCount,
    Integer acceptCount) {}
