package com.ojjudge.worker.repo;

/**
 * 判题所需的题目限制。读取时不过滤上下架和逻辑删除。
 *
 * @param id 题目 ID
 * @param timeLimitMs 时间限制，毫秒
 * @param memoryLimitKb 内存限制，KB
 * @author jacobzp
 */
public record ProblemJudgeData(long id, int timeLimitMs, int memoryLimitKb) {}
