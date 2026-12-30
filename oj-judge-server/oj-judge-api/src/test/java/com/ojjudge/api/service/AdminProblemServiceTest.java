package com.ojjudge.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.ojjudge.api.dto.ProblemCaseSaveItem;
import com.ojjudge.api.dto.ProblemCasesSaveRequest;
import com.ojjudge.api.entity.ProblemCaseEntity;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.mapper.ProblemCaseMapper;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 管理端题目服务：无用例不能发布，下架仅允许已发布题目，覆盖保存会重写样例。
 *
 * @author jacobzp
 */
@ExtendWith(MockitoExtension.class)
class AdminProblemServiceTest {

    @Mock private ProblemMapper problemMapper;
    @Mock private ProblemCaseMapper problemCaseMapper;

    private AdminProblemService adminProblemService;

    @BeforeEach
    void setUp() {
        adminProblemService = new AdminProblemService(problemMapper, problemCaseMapper);
    }

    @Test
    void publishWithoutCasesFails() {
        when(problemMapper.selectById(2001L)).thenReturn(draftProblem());
        when(problemCaseMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        BizException ex =
                assertThrows(BizException.class, () -> adminProblemService.publish(2001L));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
        verify(problemMapper, never()).updateById(any(ProblemEntity.class));
    }

    @Test
    void archiveDraftFails() {
        when(problemMapper.selectById(2001L)).thenReturn(draftProblem());

        BizException ex =
                assertThrows(BizException.class, () -> adminProblemService.archive(2001L));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
    }

    @Test
    void saveCasesRewritesSamplesFromSampleFlag() {
        when(problemMapper.selectById(2001L)).thenReturn(draftProblem());
        when(problemCaseMapper.delete(any(Wrapper.class))).thenReturn(1);
        when(problemCaseMapper.insert(any(ProblemCaseEntity.class))).thenReturn(1);
        when(problemMapper.updateById(any(ProblemEntity.class))).thenReturn(1);

        ProblemCaseSaveItem sample = new ProblemCaseSaveItem();
        sample.setSeq(1);
        sample.setInputData("1 2\n");
        sample.setOutputData("3\n");
        sample.setSample(true);
        ProblemCaseSaveItem hidden = new ProblemCaseSaveItem();
        hidden.setSeq(2);
        hidden.setInputData("100 200\n");
        hidden.setOutputData("300\n");
        hidden.setSample(false);
        ProblemCasesSaveRequest request = new ProblemCasesSaveRequest();
        request.setCases(List.of(sample, hidden));

        adminProblemService.saveCases(2001L, request);

        ArgumentCaptor<ProblemEntity> captor = ArgumentCaptor.forClass(ProblemEntity.class);
        verify(problemMapper).updateById(captor.capture());
        assertEquals(1, captor.getValue().getSamples().size());
        assertEquals("1 2\n", captor.getValue().getSamples().get(0).getInput());
    }

    @Test
    void saveCasesRejectsNonContinuousSeq() {
        when(problemMapper.selectById(2001L)).thenReturn(draftProblem());
        ProblemCaseSaveItem first = new ProblemCaseSaveItem();
        first.setSeq(1);
        first.setInputData("1\n");
        first.setOutputData("1\n");
        ProblemCaseSaveItem third = new ProblemCaseSaveItem();
        third.setSeq(3);
        third.setInputData("2\n");
        third.setOutputData("2\n");
        ProblemCasesSaveRequest request = new ProblemCasesSaveRequest();
        request.setCases(List.of(first, third));

        BizException ex =
                assertThrows(
                        BizException.class, () -> adminProblemService.saveCases(2001L, request));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
        verify(problemCaseMapper, never()).delete(any(Wrapper.class));
    }

    @Test
    void saveCasesRejectsOversizedInput() {
        when(problemMapper.selectById(2001L)).thenReturn(draftProblem());
        ProblemCaseSaveItem item = new ProblemCaseSaveItem();
        item.setSeq(1);
        item.setInputData("a".repeat(8 * 1024 * 1024 + 1));
        item.setOutputData("1\n");
        ProblemCasesSaveRequest request = new ProblemCasesSaveRequest();
        request.setCases(List.of(item));

        BizException ex =
                assertThrows(
                        BizException.class, () -> adminProblemService.saveCases(2001L, request));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
        verify(problemCaseMapper, never()).delete(any(Wrapper.class));
    }

    private static ProblemEntity draftProblem() {
        ProblemEntity entity = new ProblemEntity();
        entity.setId(2001L);
        entity.setTitle("A+B");
        entity.setDifficulty("easy");
        entity.setStatus("draft");
        entity.setTags(List.of());
        entity.setLanguages(List.of("cpp"));
        return entity;
    }
}
