package com.ojjudge.api.dto;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 创建提交成功后立即返回的编号与初始状态。
 *
 * @author jacobzp
 */
public record SubmissionCreateResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long submissionId, String status) {}
