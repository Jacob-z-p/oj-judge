package com.ojjudge.common.judge;

import com.ojjudge.common.enums.Verdict;
import java.util.List;

/**
 * {@code submission.judge_info} 结构。只保存限制、编译信息和各用例结论，不含用例输入输出和程序输出。
 *
 * @param timeLimitMs 本次判题使用的时间限制
 * @param memoryLimitKb 本次判题使用的内存限制
 * @param totalCases 题目用例总数
 * @param compileMessage 仅 CE 时有值，最多 4096 个字符
 * @param cases 已判定的用例
 * @author jacobzp
 */
public record JudgeInfo(
        Integer timeLimitMs,
        Integer memoryLimitKb,
        Integer totalCases,
        String compileMessage,
        List<JudgeCaseInfo> cases) {

    /**
     * 单条已判定用例。
     *
     * @param seq 用例序号
     * @param verdict 该用例结论
     * @param timeUsedMs 耗时，毫秒
     * @param memoryUsedKb 内存，KB
     */
    public record JudgeCaseInfo(
            Integer seq, Verdict verdict, Integer timeUsedMs, Integer memoryUsedKb) {}
}
