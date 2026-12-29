package com.ojjudge.api.dto;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 管理端用例。{@code sample} 为 {@code true} 表示公开样例。
 *
 * @author jacobzp
 */
public record AdminProblemCaseResponse(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        Integer seq,
        String inputData,
        String outputData,
        boolean sample,
        Integer score) {}
