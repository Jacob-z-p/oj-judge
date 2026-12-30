package com.ojjudge.api.dto;

import java.time.LocalDateTime;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 本人提交列表项。不含源代码和判题详情。
 *
 * @author jacobzp
 */
public record SubmissionListItem(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        @JsonSerialize(using = ToStringSerializer.class) Long problemId,
        String problemTitle,
        String language,
        String status,
        String verdict,
        Integer timeUsedMs,
        Integer memoryUsedKb,
        LocalDateTime createdAt) {}
