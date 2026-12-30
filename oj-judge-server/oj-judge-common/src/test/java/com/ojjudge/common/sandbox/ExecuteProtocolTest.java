package com.ojjudge.common.sandbox;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.common.judge.JudgeStreams;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 沙箱协议对象的 {@code toString()} 不得泄露代码、用例和程序输出。
 *
 * @author jacobzp
 */
class ExecuteProtocolTest {

    @Test
    void requestToStringOmitsCodeAndCaseInput() {
        ExecuteRequest request =
                new ExecuteRequest(
                        "3001",
                        JudgeLanguage.cpp,
                        "SECRET_SOURCE_CODE",
                        1000,
                        262144,
                        List.of(new ExecuteCase(1, "SECRET_CASE_INPUT", 1048576)));

        String text = request.toString();
        assertTrue(text.contains("3001"));
        assertTrue(text.contains("cpp"));
        assertFalse(text.contains("SECRET_SOURCE_CODE"));
        assertFalse(text.contains("SECRET_CASE_INPUT"));
        assertFalse(request.cases().get(0).toString().contains("SECRET_CASE_INPUT"));
    }

    @Test
    void resultToStringOmitsStdoutAndStderr() {
        CaseExecResult result =
                new CaseExecResult(
                        1, CaseExecStatus.OK, "SECRET_STDOUT", "SECRET_STDERR", 3, 3584, 0);
        ExecuteResponse response =
                new ExecuteResponse(new CompileResult(true, ""), List.of(result));

        assertFalse(result.toString().contains("SECRET_STDOUT"));
        assertFalse(result.toString().contains("SECRET_STDERR"));
        assertFalse(response.toString().contains("SECRET_STDOUT"));
        assertTrue(response.toString().contains("compileSuccess=true"));
    }

    @Test
    void streamAndLimitConstantsMatchContract() {
        assertTrue(JudgeStreams.STREAM.equals("oj:judge:stream"));
        assertTrue(JudgeStreams.GROUP.equals("oj-judge-workers"));
        assertTrue(JudgeStreams.DLQ.equals("oj:judge:dlq"));
        assertTrue(JudgeStreams.FIELD_SUBMISSION_ID.equals("submissionId"));
        assertTrue(JudgeStreams.FIELD_TRACE_ID.equals("traceId"));
        assertTrue(JudgeLimits.CODE_MAX_BYTES == 65536);
        assertTrue(JudgeLimits.DISPATCH_DELAY_SECONDS == 60);
    }
}
