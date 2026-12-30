package com.ojjudge.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.ojjudge.api.dto.SubmissionDetailResponse;
import com.ojjudge.api.entity.SubmissionEntity;
import com.ojjudge.common.enums.Verdict;
import com.ojjudge.common.judge.JudgeInfo;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 详情字段按 PUBLIC / OWNER / ADMIN 裁剪。
 *
 * @author jacobzp
 */
class SubmissionMappingsTest {

    @Test
    void publicAccessHidesCodeAndJudgeFields() {
        SubmissionDetailResponse detail =
                SubmissionMappings.toDetail(
                        finished(), "A+B", "Alice", SubmissionRules.ACCESS_PUBLIC);
        assertEquals("PUBLIC", detail.getAccess());
        assertNull(detail.getCode());
        assertNull(detail.getMessage());
        assertNull(detail.getCompileMessage());
        assertNull(detail.getFailedCaseSeq());
        assertNull(detail.getRetryCount());
        assertNull(detail.getJudgeInfo());
        assertEquals("WA", detail.getVerdict());
    }

    @Test
    void ownerSeesCodeButNotJudgeInfo() {
        SubmissionDetailResponse detail =
                SubmissionMappings.toDetail(
                        finished(), "A+B", "Alice", SubmissionRules.ACCESS_OWNER);
        assertEquals("OWNER", detail.getAccess());
        assertEquals("int main(){}", detail.getCode());
        assertEquals("输出与期望不一致", detail.getMessage());
        assertEquals("compile failed", detail.getCompileMessage());
        assertNull(detail.getFailedCaseSeq());
        assertNull(detail.getRetryCount());
        assertNull(detail.getJudgeInfo());
    }

    @Test
    void adminSeesAllJudgeFields() {
        SubmissionDetailResponse detail =
                SubmissionMappings.toDetail(
                        finished(), "A+B", "Alice", SubmissionRules.ACCESS_ADMIN);
        assertEquals("ADMIN", detail.getAccess());
        assertEquals("int main(){}", detail.getCode());
        assertEquals(2, detail.getFailedCaseSeq());
        assertEquals(0, detail.getRetryCount());
        assertEquals(2, detail.getJudgeInfo().totalCases());
    }

    private static SubmissionEntity finished() {
        SubmissionEntity entity = new SubmissionEntity();
        entity.setId(3001L);
        entity.setProblemId(2001L);
        entity.setUserId(1001L);
        entity.setLanguage("cpp");
        entity.setCode("int main(){}");
        entity.setStatus("FINISHED");
        entity.setVerdict("WA");
        entity.setTimeUsedMs(3);
        entity.setMemoryUsedKb(3584);
        entity.setFailedCaseSeq(2);
        entity.setMessage("输出与期望不一致");
        entity.setRetryCount(0);
        entity.setCreatedAt(LocalDateTime.of(2026, 12, 30, 18, 0, 0));
        entity.setJudgedAt(LocalDateTime.of(2026, 12, 30, 18, 0, 2));
        entity.setJudgeInfo(
                new JudgeInfo(
                        1000,
                        262144,
                        2,
                        "compile failed",
                        List.of(new JudgeInfo.JudgeCaseInfo(1, Verdict.AC, 3, 3584))));
        return entity;
    }
}
