package com.ojjudge.api.dto;

/**
 * 公开样例。只含对用户可见的输入输出，不含隐藏用例。
 *
 * @author jacobzp
 */
public record ProblemSampleResponse(Integer seq, String input, String output) {}
