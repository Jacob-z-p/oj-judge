package com.ojjudge.common.sandbox;

import java.util.List;

/**
 * {@code POST /internal/execute} 成功时的根 JSON。编译失败时 {@code results} 为空数组。
 *
 * @param compile 编译结果
 * @param results 按 seq 顺序的执行结果前缀
 * @author jacobzp
 */
public record ExecuteResponse(CompileResult compile, List<CaseExecResult> results) {

    @Override
    public String toString() {
        int resultCount = results == null ? 0 : results.size();
        Boolean compileSuccess = compile == null ? null : compile.success();
        return "ExecuteResponse[compileSuccess="
                + compileSuccess
                + ", resultCount="
                + resultCount
                + "]";
    }
}
