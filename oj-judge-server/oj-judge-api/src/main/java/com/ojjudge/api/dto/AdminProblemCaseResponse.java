package com.ojjudge.api.dto;

/**
 * 管理端用例。{@code sample} 为 {@code true} 表示公开样例。
 *
 * @author jacobzp
 */
public record AdminProblemCaseResponse(
    Long id, Integer seq, String inputData, String outputData, boolean sample, Integer score) {}
