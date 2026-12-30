package com.ojjudge.common.sandbox;

import com.ojjudge.common.enums.JudgeLanguage;
import java.util.List;

/**
 * {@code POST /internal/execute} 请求体。{@code toString()} 不输出源代码和用例内容。
 *
 * @param submissionId 提交 ID，1 到 32 位数字，仅用于日志和标签
 * @param language 语言
 * @param code 源代码
 * @param timeLimitMs 时间限制，毫秒
 * @param memoryLimitKb 内存限制，KB
 * @param cases 用例列表
 * @author jacobzp
 */
public record ExecuteRequest(
        String submissionId,
        JudgeLanguage language,
        String code,
        Integer timeLimitMs,
        Integer memoryLimitKb,
        List<ExecuteCase> cases) {

    @Override
    public String toString() {
        int caseCount = cases == null ? 0 : cases.size();
        return "ExecuteRequest[submissionId="
                + submissionId
                + ", language="
                + language
                + ", timeLimitMs="
                + timeLimitMs
                + ", memoryLimitKb="
                + memoryLimitKb
                + ", caseCount="
                + caseCount
                + "]";
    }
}
