package com.ojjudge.api.dto;

import java.time.LocalDateTime;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 管理端全站提交列表项。含用户、失败用例序号和重试次数。
 *
 * @author jacobzp
 */
public record AdminSubmissionListItem(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        @JsonSerialize(using = ToStringSerializer.class) Long problemId,
        String problemTitle,
        @JsonSerialize(using = ToStringSerializer.class) Long userId,
        String username,
        String nickname,
        String language,
        String status,
        String verdict,
        Integer timeUsedMs,
        Integer memoryUsedKb,
        Integer failedCaseSeq,
        Integer retryCount,
        LocalDateTime createdAt,
        LocalDateTime judgedAt) {}
