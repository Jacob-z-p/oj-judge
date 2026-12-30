package com.ojjudge.sandbox.exec;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 执行请求校验测试。
 *
 * @author jacobzp
 */
class ExecuteRequestValidatorTest {

    private final ExecuteRequestValidator validator = new ExecuteRequestValidator();

    @Test
    void acceptsValidRequest() {
        assertDoesNotThrow(() -> validator.validate(valid()));
    }

    @Test
    void rejectsBlankCode() {
        ExecuteRequest request =
                new ExecuteRequest(
                        "3001",
                        JudgeLanguage.cpp,
                        "  ",
                        1000,
                        262144,
                        List.of(new ExecuteCase(1, "1 2\n", null)));
        assertThrows(BizException.class, () -> validator.validate(request));
    }

    @Test
    void rejectsNonIncreasingSeq() {
        ExecuteRequest request =
                new ExecuteRequest(
                        "3001",
                        JudgeLanguage.cpp,
                        "int main(){return 0;}",
                        1000,
                        262144,
                        List.of(new ExecuteCase(2, "a", null), new ExecuteCase(1, "b", null)));
        assertThrows(BizException.class, () -> validator.validate(request));
    }

    private static ExecuteRequest valid() {
        return new ExecuteRequest(
                "3001",
                JudgeLanguage.cpp,
                "int main(){return 0;}",
                1000,
                262144,
                List.of(new ExecuteCase(1, "1 2\n", 1048576)));
    }
}
