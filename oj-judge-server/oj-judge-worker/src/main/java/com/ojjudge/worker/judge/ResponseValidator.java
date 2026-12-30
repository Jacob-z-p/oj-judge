package com.ojjudge.worker.judge;

import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.CompileResult;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteResponse;
import java.util.List;

/**
 * 校验沙箱成功响应是否符合协议。不满足视为可重试失败。{@code compile} 与 {@code results} 的「非空」指非 {@code null}。
 *
 * @author jacobzp
 */
public final class ResponseValidator {

    private ResponseValidator() {}

    /**
     * 校验响应与请求用例是否匹配。
     *
     * @param requestCases 请求中的用例
     * @param response 沙箱 200 响应
     * @return 合法时为 {@code true}
     */
    public static boolean isValid(List<ExecuteCase> requestCases, ExecuteResponse response) {
        if (response == null || requestCases == null) {
            return false;
        }
        CompileResult compile = response.compile();
        List<CaseExecResult> results = response.results();
        if (compile == null || compile.success() == null || results == null) {
            return false;
        }
        if (!compile.success()) {
            return results.isEmpty();
        }
        if (results.isEmpty() || results.size() > requestCases.size()) {
            return false;
        }
        for (int i = 0; i < results.size(); i++) {
            CaseExecResult result = results.get(i);
            ExecuteCase expected = requestCases.get(i);
            if (!isComplete(result)
                    || expected.seq() == null
                    || !expected.seq().equals(result.seq())) {
                return false;
            }
            boolean last = i == results.size() - 1;
            if (!last && result.status() != CaseExecStatus.OK) {
                return false;
            }
        }
        CaseExecResult last = results.get(results.size() - 1);
        return last.status() != CaseExecStatus.OK || results.size() == requestCases.size();
    }

    private static boolean isComplete(CaseExecResult result) {
        return result != null
                && result.seq() != null
                && result.status() != null
                && result.stdout() != null
                && result.timeUsedMs() != null
                && result.memoryUsedKb() != null
                && result.exitCode() != null;
    }
}
