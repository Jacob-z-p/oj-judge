package com.ojjudge.api.dto;

import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 创建题目成功后返回的编号。
 *
 * @author jacobzp
 */
public record ProblemIdResponse(@JsonSerialize(using = ToStringSerializer.class) Long id) {}
