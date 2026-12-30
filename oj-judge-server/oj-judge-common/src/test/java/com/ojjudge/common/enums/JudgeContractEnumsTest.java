package com.ojjudge.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ojjudge.common.sandbox.CaseExecStatus;
import org.junit.jupiter.api.Test;

/**
 * 共享判题枚举的编码与解析。
 *
 * @author jacobzp
 */
class JudgeContractEnumsTest {

    @Test
    void languagesUseLowercaseCodes() {
        assertEquals("cpp", JudgeLanguage.cpp.getCode());
        assertEquals("java", JudgeLanguage.java.getCode());
        assertEquals("python", JudgeLanguage.python.getCode());
        assertEquals("go", JudgeLanguage.go.getCode());
        assertEquals(JudgeLanguage.cpp, JudgeLanguage.fromCode("cpp"));
        assertNull(JudgeLanguage.fromCode("CPP"));
        assertNull(JudgeLanguage.fromCode("rust"));
        assertNull(JudgeLanguage.fromCode(null));
    }

    @Test
    void submissionStatusAndVerdictParseExactCodes() {
        assertEquals(SubmissionStatus.PENDING, SubmissionStatus.fromCode("PENDING"));
        assertEquals(SubmissionStatus.FAILED, SubmissionStatus.fromCode("FAILED"));
        assertTrue(SubmissionStatus.FINISHED.isTerminal());
        assertFalse(SubmissionStatus.JUDGING.isTerminal());
        assertNull(SubmissionStatus.fromCode("pending"));

        assertEquals(Verdict.AC, Verdict.fromCode("AC"));
        assertEquals(Verdict.SE, Verdict.fromCode("SE"));
        assertNull(Verdict.fromCode("ac"));
        assertEquals(CaseExecStatus.OK, CaseExecStatus.fromCode("OK"));
        assertEquals(CaseExecStatus.OLE, CaseExecStatus.fromCode("OLE"));
        assertNull(CaseExecStatus.fromCode("WA"));
    }
}
