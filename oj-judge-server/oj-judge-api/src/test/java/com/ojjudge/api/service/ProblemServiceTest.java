package com.ojjudge.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ojjudge.api.dto.ProblemPublicDetailResponse;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.entity.SampleItem;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 公开题目服务：草稿不可见，详情样例来自 {@code problem.samples}。
 *
 * @author jacobzp
 */
@ExtendWith(MockitoExtension.class)
class ProblemServiceTest {

    @Mock private ProblemMapper problemMapper;

    private ProblemService problemService;

    @BeforeEach
    void setUp() {
        problemService = new ProblemService(problemMapper);
    }

    @Test
    void draftDetailIsNotFound() {
        ProblemEntity draft = publishedProblem();
        draft.setStatus("draft");
        when(problemMapper.selectById(2001L)).thenReturn(draft);

        BizException ex =
                assertThrows(BizException.class, () -> problemService.getPublicDetail(2001L));
        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void publicDetailUsesProblemSamples() {
        when(problemMapper.selectById(2001L)).thenReturn(publishedProblem());

        ProblemPublicDetailResponse detail = problemService.getPublicDetail(2001L);
        assertEquals("A+B", detail.title());
        assertEquals(1, detail.samples().size());
        assertEquals("1 2\n", detail.samples().get(0).input());
        assertEquals(0.0d, detail.acceptRate());
    }

    @Test
    void listPublicMapsAcceptRateToZero() {
        Page<ProblemEntity> page = new Page<>(1, 20);
        page.setRecords(List.of(publishedProblem()));
        page.setTotal(1);
        when(problemMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);

        PageResult<?> result = problemService.listPublic(1, 20, null, "入门", "easy");
        assertEquals(1, result.getTotal());
        assertEquals(
                0.0d,
                ((com.ojjudge.api.dto.ProblemPublicListItem) result.getList().get(0)).acceptRate());
    }

    private static ProblemEntity publishedProblem() {
        ProblemEntity entity = new ProblemEntity();
        entity.setId(2001L);
        entity.setTitle("A+B");
        entity.setSlug("a-plus-b");
        entity.setDifficulty("easy");
        entity.setTags(List.of("入门"));
        entity.setStatementMd("求两数之和");
        entity.setInputDesc("两个整数");
        entity.setOutputDesc("一个整数");
        SampleItem sample = new SampleItem();
        sample.setSeq(1);
        sample.setInput("1 2\n");
        sample.setOutput("3\n");
        entity.setSamples(List.of(sample));
        entity.setAnswerMd("参考说明不应出现在公开详情");
        entity.setTimeLimitMs(1000);
        entity.setMemoryLimitKb(262144);
        entity.setLanguages(List.of("cpp", "java", "python", "go"));
        entity.setStatus("published");
        entity.setSubmitCount(0);
        entity.setAcceptCount(0);
        entity.setCreatedBy(1L);
        return entity;
    }
}
