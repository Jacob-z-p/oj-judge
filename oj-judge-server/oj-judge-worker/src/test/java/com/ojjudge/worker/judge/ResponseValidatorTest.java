package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.CompileResult;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 沙箱响应协议校验。
 *
 * @author jacobzp
 */
class ResponseValidatorTest {

    private static final List<ExecuteCase> CASES =
            List.of(new ExecuteCase(1, "1 2\n", 1048576), new ExecuteCase(2, "100 200\n", 1048576));

    @Test
    void compileFailureRequiresEmptyResults() {
        assertTrue(
                ResponseValidator.isValid(
                        CASES, new ExecuteResponse(new CompileResult(false, "err"), List.of())));
        assertFalse(
                ResponseValidator.isValid(
                        CASES,
                        new ExecuteResponse(
                                new CompileResult(false, "err"), List.of(ok(1, "3\n")))));
    }

    @Test
    void successRequiresPrefixSeqAndStopsAtFirstNonOk() {
        assertTrue(
                ResponseValidator.isValid(
                        CASES,
                        new ExecuteResponse(
                                new CompileResult(true, ""),
                                List.of(ok(1, "3\n"), ok(2, "300\n")))));
        assertTrue(
                ResponseValidator.isValid(
                        CASES,
                        new ExecuteResponse(
                                new CompileResult(true, ""),
                                List.of(status(1, CaseExecStatus.TLE)))));
        assertFalse(
                ResponseValidator.isValid(
                        CASES,
                        new ExecuteResponse(new CompileResult(true, ""), List.of(ok(1, "3\n")))));
        assertFalse(
                ResponseValidator.isValid(
                        CASES,
                        new ExecuteResponse(
                                new CompileResult(true, ""),
                                List.of(status(1, CaseExecStatus.TLE), ok(2, "300\n")))));
    }

    @Test
    void rejectsNullCompileOrResults() {
        assertFalse(ResponseValidator.isValid(CASES, new ExecuteResponse(null, List.of())));
        assertFalse(
                ResponseValidator.isValid(
                        CASES, new ExecuteResponse(new CompileResult(true, ""), null)));
    }

    private static CaseExecResult ok(int seq, String stdout) {
        return new CaseExecResult(seq, CaseExecStatus.OK, stdout, "", 1, 100, 0);
    }

    private static CaseExecResult status(int seq, CaseExecStatus status) {
        return new CaseExecResult(seq, status, "", "", 1, 100, 1);
    }
}
