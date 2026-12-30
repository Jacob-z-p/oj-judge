package com.ojjudge.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * 通过率按 0 到 1 四舍五入保留 4 位小数。
 *
 * @author jacobzp
 */
class ProblemRulesAcceptRateTest {

    @Test
    void zeroSubmitCountReturnsZero() {
        assertEquals(0.0d, ProblemRules.acceptRate(0, 0));
        assertEquals(0.0d, ProblemRules.acceptRate(1, null));
    }

    @Test
    void roundsHalfUpToFourDecimals() {
        assertEquals(0.3333d, ProblemRules.acceptRate(1, 3));
        assertEquals(0.6667d, ProblemRules.acceptRate(2, 3));
        assertEquals(1.0d, ProblemRules.acceptRate(5, 5));
    }
}
