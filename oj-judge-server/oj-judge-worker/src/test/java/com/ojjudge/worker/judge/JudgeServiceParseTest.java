package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * 消息字段解析。
 *
 * @author jacobzp
 */
class JudgeServiceParseTest {

    @Test
    void parseSubmissionIdAcceptsDigitsOnly() {
        assertEquals(3001L, JudgeService.parseSubmissionId("3001"));
        assertNull(JudgeService.parseSubmissionId(""));
        assertNull(JudgeService.parseSubmissionId("30a1"));
        assertNull(JudgeService.parseSubmissionId(null));
    }
}
