package com.ojjudge.worker.judge;

import com.ojjudge.common.enums.Verdict;
import com.ojjudge.common.judge.JudgeInfo;
import com.ojjudge.common.judge.JudgeInfo.JudgeCaseInfo;
import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.ExecuteResponse;
import java.util.ArrayList;
import java.util.List;

/**
 * 按编译失败、用例状态、输出比对的顺序给出结论，遇到首个失败即停止。
 *
 * @author jacobzp
 */
public final class VerdictEvaluator {

    private VerdictEvaluator() {}

    /**
     * 根据沙箱响应和期望输出判定。调用前须已通过响应校验。
     *
     * @param timeLimitMs 本次时间限制
     * @param memoryLimitKb 本次内存限制
     * @param expectedOutputs 按 seq 顺序的期望输出
     * @param response 沙箱成功响应
     * @return 判定结果
     */
    public static JudgeOutcome evaluate(
            int timeLimitMs,
            int memoryLimitKb,
            List<String> expectedOutputs,
            ExecuteResponse response) {
        int totalCases = expectedOutputs.size();
        if (Boolean.FALSE.equals(response.compile().success())) {
            String compileMessage =
                    JudgeTexts.truncate(
                            nullToEmpty(response.compile().message()),
                            JudgeLimits.COMPILE_MESSAGE_MAX_CHARS);
            String summary =
                    JudgeTexts.truncate(compileMessage, JudgeLimits.SUBMISSION_MESSAGE_MAX_CHARS);
            JudgeInfo info =
                    new JudgeInfo(
                            timeLimitMs, memoryLimitKb, totalCases, compileMessage, List.of());
            return new JudgeOutcome(Verdict.CE, null, null, null, summary, info);
        }

        List<JudgeCaseInfo> judged = new ArrayList<>();
        int maxTime = 0;
        int maxMemory = 0;
        List<CaseExecResult> results = response.results();
        for (int i = 0; i < results.size(); i++) {
            CaseExecResult result = results.get(i);
            int timeUsed = result.timeUsedMs();
            int memoryUsed = result.memoryUsedKb();
            maxTime = Math.max(maxTime, timeUsed);
            maxMemory = Math.max(maxMemory, memoryUsed);
            Verdict caseVerdict = verdictOf(result, expectedOutputs.get(i));
            judged.add(new JudgeCaseInfo(result.seq(), caseVerdict, timeUsed, memoryUsed));
            if (caseVerdict != Verdict.AC) {
                JudgeInfo info =
                        new JudgeInfo(
                                timeLimitMs, memoryLimitKb, totalCases, null, List.copyOf(judged));
                return new JudgeOutcome(
                        caseVerdict,
                        maxTime,
                        maxMemory,
                        result.seq(),
                        messageOf(caseVerdict, result.exitCode()),
                        info);
            }
        }
        JudgeInfo info =
                new JudgeInfo(timeLimitMs, memoryLimitKb, totalCases, null, List.copyOf(judged));
        return new JudgeOutcome(Verdict.AC, maxTime, maxMemory, null, null, info);
    }

    private static Verdict verdictOf(CaseExecResult result, String expectedOutput) {
        CaseExecStatus status = result.status();
        if (status != CaseExecStatus.OK) {
            return Verdict.valueOf(status.name());
        }
        String actual = OutputNormalizer.normalize(result.stdout());
        String expected = OutputNormalizer.normalize(expectedOutput);
        return actual.equals(expected) ? Verdict.AC : Verdict.WA;
    }

    static String messageOf(Verdict verdict, Integer exitCode) {
        return switch (verdict) {
            case AC -> null;
            case WA -> "输出与期望不一致";
            case TLE -> "超出时间限制";
            case MLE -> "超出内存限制";
            case OLE -> "超出输出限制";
            case RE -> "运行时错误（退出码 " + (exitCode == null ? 0 : exitCode) + "）";
            case CE -> null;
            case SE -> "判题服务异常，请稍后重新提交";
        };
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }
}
