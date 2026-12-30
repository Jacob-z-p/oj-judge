package com.ojjudge.worker.judge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * 输出上限与不切开代理对的截断。
 *
 * @author jacobzp
 */
class JudgeTextsTest {

    @Test
    void outputLimitUsesAtLeastOneMegabyteAndAtMostSixteen() {
        assertEquals(1024 * 1024, JudgeTexts.outputLimitFor(""));
        assertEquals(1024 * 1024, JudgeTexts.outputLimitFor("abc"));
        String twoMb = "x".repeat(2 * 1024 * 1024);
        assertEquals(4 * 1024 * 1024, JudgeTexts.outputLimitFor(twoMb));
        String twentyMb = "x".repeat(20 * 1024 * 1024);
        assertEquals(16 * 1024 * 1024, JudgeTexts.outputLimitFor(twentyMb));
    }

    @Test
    void truncateDoesNotSplitSurrogatePair() {
        String text = "ab\uD83D\uDE00cd";
        assertEquals("ab", JudgeTexts.truncate(text, 3));
        assertEquals("ab\uD83D\uDE00", JudgeTexts.truncate(text, 4));
        assertEquals(text, JudgeTexts.truncate(text, 10));
    }
}
