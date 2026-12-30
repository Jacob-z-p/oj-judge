package com.ojjudge.sandbox.exec;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * 校验 {@code POST /internal/execute} 请求。
 *
 * @author jacobzp
 */
@Component
public class ExecuteRequestValidator {

    public void validate(ExecuteRequest request) {
        if (request == null) {
            throw badRequest("请求体不能为空");
        }
        if (request.submissionId() == null
                || !request.submissionId()
                        .matches(
                                "\\d{"
                                        + JudgeLimits.SUBMISSION_ID_MIN_DIGITS
                                        + ","
                                        + JudgeLimits.SUBMISSION_ID_MAX_DIGITS
                                        + "}")) {
            throw badRequest("submissionId 不合法");
        }
        if (request.language() == null
                || JudgeLanguage.fromCode(request.language().getCode()) == null) {
            throw badRequest("language 不支持");
        }
        if (request.code() == null || request.code().isBlank()) {
            throw badRequest("code 不能为空");
        }
        if (request.code().getBytes(StandardCharsets.UTF_8).length > JudgeLimits.CODE_MAX_BYTES) {
            throw badRequest("code 超过长度限制");
        }
        if (request.timeLimitMs() == null
                || request.timeLimitMs() < JudgeLimits.TIME_LIMIT_MS_MIN
                || request.timeLimitMs() > JudgeLimits.TIME_LIMIT_MS_MAX) {
            throw badRequest("timeLimitMs 超出范围");
        }
        if (request.memoryLimitKb() == null
                || request.memoryLimitKb() < JudgeLimits.MEMORY_LIMIT_KB_MIN
                || request.memoryLimitKb() > JudgeLimits.MEMORY_LIMIT_KB_MAX) {
            throw badRequest("memoryLimitKb 超出范围");
        }
        List<ExecuteCase> cases = request.cases();
        if (cases == null
                || cases.size() < JudgeLimits.MIN_CASES
                || cases.size() > JudgeLimits.MAX_CASES) {
            throw badRequest("cases 数量不合法");
        }
        int prev = 0;
        long total = 0;
        for (ExecuteCase item : cases) {
            if (item == null || item.seq() == null || item.seq() <= prev) {
                throw badRequest("cases.seq 必须为正且严格递增");
            }
            prev = item.seq();
            if (item.input() == null) {
                throw badRequest("input 不能为空");
            }
            int inputBytes = item.input().getBytes(StandardCharsets.UTF_8).length;
            if (inputBytes > JudgeLimits.CASE_IO_MAX_BYTES) {
                throw badRequest("单条用例输入超过限制");
            }
            total += inputBytes;
            if (total > JudgeLimits.CASES_TOTAL_MAX_BYTES) {
                throw badRequest("用例输入合计超过限制");
            }
            int limit = outputLimit(item);
            if (limit < JudgeLimits.OUTPUT_LIMIT_BYTES_MIN
                    || limit > JudgeLimits.OUTPUT_LIMIT_BYTES_MAX) {
                throw badRequest("outputLimitBytes 超出范围");
            }
        }
    }

    public static int outputLimit(ExecuteCase item) {
        if (item.outputLimitBytes() == null) {
            return JudgeLimits.OUTPUT_LIMIT_BYTES_DEFAULT;
        }
        return item.outputLimitBytes();
    }

    private static BizException badRequest(String message) {
        return new BizException(ErrorCode.BAD_REQUEST, message);
    }
}
