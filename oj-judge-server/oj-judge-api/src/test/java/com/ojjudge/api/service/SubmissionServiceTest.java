package com.ojjudge.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ojjudge.api.dto.SubmissionCreateRequest;
import com.ojjudge.api.dto.SubmissionCreateResponse;
import com.ojjudge.api.dto.SubmissionDetailResponse;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.entity.SubmissionEntity;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.api.mapper.SubmissionMapper;
import com.ojjudge.api.security.AuthUser;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 提交校验、落库与详情可见性。
 *
 * @author jacobzp
 */
@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @Mock private SubmissionMapper submissionMapper;
    @Mock private ProblemMapper problemMapper;
    @Mock private JudgeQueueProducer judgeQueueProducer;
    @Mock private JdbcTemplate jdbcTemplate;

    private SubmissionService submissionService;

    @BeforeEach
    void setUp() {
        submissionService =
                new SubmissionService(
                        submissionMapper, problemMapper, judgeQueueProducer, jdbcTemplate);
    }

    @Test
    void createRejectsBlankCode() {
        SubmissionCreateRequest request = request("2001", "cpp", "   ");
        BizException ex =
                assertThrows(BizException.class, () -> submissionService.create(user(), request));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
        verify(submissionMapper, never()).insert(any(SubmissionEntity.class));
    }

    @Test
    void createRejectsUnpublishedProblem() {
        ProblemEntity draft = publishedProblem();
        draft.setStatus("draft");
        when(problemMapper.selectById(2001L)).thenReturn(draft);

        BizException ex =
                assertThrows(
                        BizException.class,
                        () ->
                                submissionService.create(
                                        user(), request("2001", "cpp", "int main(){}")));
        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createRejectsUnsupportedLanguage() {
        ProblemEntity problem = publishedProblem();
        problem.setLanguages(List.of("cpp"));
        when(problemMapper.selectById(2001L)).thenReturn(problem);

        BizException ex =
                assertThrows(
                        BizException.class,
                        () ->
                                submissionService.create(
                                        user(), request("2001", "java", "class Main {}")));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
    }

    @Test
    void createPersistsPendingAndEnqueues() {
        when(problemMapper.selectById(2001L)).thenReturn(publishedProblem());
        when(submissionMapper.insert(any(SubmissionEntity.class)))
                .thenAnswer(invocation -> {
                    SubmissionEntity entity = invocation.getArgument(0);
                    entity.setId(3001L);
                    return 1;
                });
        when(submissionMapper.scheduleDispatch(anyLong(), anyInt())).thenReturn(1);

        SubmissionCreateResponse response =
                submissionService.create(user(), request("2001", "cpp", "int main(){return 0;}"));

        assertEquals(3001L, response.submissionId());
        assertEquals("PENDING", response.status());
        ArgumentCaptor<SubmissionEntity> captor = ArgumentCaptor.forClass(SubmissionEntity.class);
        verify(submissionMapper).insert(captor.capture());
        assertEquals("PENDING", captor.getValue().getStatus());
        assertEquals("int main(){return 0;}", captor.getValue().getCode());
        verify(judgeQueueProducer).enqueue(eq(3001L), nullable(String.class));
        verify(submissionMapper).scheduleDispatch(3001L, 60);
    }

    @Test
    void strangerCannotSeeUnpublishedProblemSubmission() {
        when(submissionMapper.selectById(3001L)).thenReturn(finishedSubmission());
        ProblemEntity archived = publishedProblem();
        archived.setStatus("archived");
        when(problemMapper.selectById(2001L)).thenReturn(archived);

        AuthUser stranger = new AuthUser(9L, "bob", "user", "active");
        BizException ex =
                assertThrows(
                        BizException.class, () -> submissionService.getDetail(stranger, 3001L));
        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void ownerCanSeeOwnSubmissionOnArchivedProblem() {
        when(submissionMapper.selectById(3001L)).thenReturn(finishedSubmission());
        SubmissionDetailResponse detail = submissionService.getDetail(user(), 3001L);
        assertEquals("OWNER", detail.getAccess());
        assertEquals("int main(){}", detail.getCode());
        assertNull(detail.getJudgeInfo());
        verify(problemMapper, never()).selectById(anyLong());
    }

    @Test
    void adminSeesJudgeInfoEvenForOwnSubmission() {
        when(submissionMapper.selectById(3001L)).thenReturn(finishedSubmission());
        AuthUser admin = new AuthUser(1001L, "admin", "admin", "active");
        SubmissionDetailResponse detail = submissionService.getDetail(admin, 3001L);
        assertEquals("ADMIN", detail.getAccess());
        assertEquals(2, detail.getFailedCaseSeq());
    }

    @Test
    void listRejectsIllegalStatus() {
        BizException ex =
                assertThrows(
                        BizException.class,
                        () ->
                                submissionService.listMine(
                                        user(), 1, 20, null, "pending", null, null));
        assertEquals(ErrorCode.BAD_REQUEST, ex.getErrorCode());
    }

    private static AuthUser user() {
        return new AuthUser(1001L, "alice", "user", "active");
    }

    private static SubmissionCreateRequest request(String problemId, String language, String code) {
        SubmissionCreateRequest request = new SubmissionCreateRequest();
        request.setProblemId(problemId);
        request.setLanguage(language);
        request.setCode(code);
        return request;
    }

    private static ProblemEntity publishedProblem() {
        ProblemEntity entity = new ProblemEntity();
        entity.setId(2001L);
        entity.setTitle("A+B");
        entity.setStatus("published");
        entity.setLanguages(List.of("cpp", "java", "python", "go"));
        return entity;
    }

    private static SubmissionEntity finishedSubmission() {
        SubmissionEntity entity = new SubmissionEntity();
        entity.setId(3001L);
        entity.setProblemId(2001L);
        entity.setUserId(1001L);
        entity.setLanguage("cpp");
        entity.setCode("int main(){}");
        entity.setStatus("FINISHED");
        entity.setVerdict("WA");
        entity.setFailedCaseSeq(2);
        entity.setMessage("输出与期望不一致");
        entity.setRetryCount(0);
        return entity;
    }
}
