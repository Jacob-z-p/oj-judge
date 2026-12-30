package com.ojjudge.worker.judge;

import com.ojjudge.common.enums.Verdict;
import com.ojjudge.common.judge.JudgeInfo;

/**
 * 一次判定的落库结果。不含用例内容和程序输出。
 *
 * @param verdict 总结论
 * @param timeUsedMs 已判定用例最大耗时，CE 时为空
 * @param memoryUsedKb 已判定用例最大内存，CE 时为空
 * @param failedCaseSeq 首个失败用例序号，AC / CE 时为空
 * @param message 错误摘要，AC 时为空
 * @param judgeInfo 判题详情
 * @author jacobzp
 */
public record JudgeOutcome(
        Verdict verdict,
        Integer timeUsedMs,
        Integer memoryUsedKb,
        Integer failedCaseSeq,
        String message,
        JudgeInfo judgeInfo) {}
