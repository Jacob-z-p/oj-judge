package com.ojjudge.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.api.config.JwtConfig;
import com.ojjudge.api.config.SecurityConfig;
import com.ojjudge.api.dto.SubmissionCreateResponse;
import com.ojjudge.api.dto.SubmissionDetailResponse;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.RestAccessDeniedHandler;
import com.ojjudge.api.security.RestAuthEntryPoint;
import com.ojjudge.api.service.JwtTokenService;
import com.ojjudge.api.service.SubmissionService;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.web.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 提交接口的 401 / 400 / 404 与详情字段省略。
 *
 * @author jacobzp
 */
@WebMvcTest(SubmissionController.class)
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    JwtTokenService.class,
    RestAuthEntryPoint.class,
    RestAccessDeniedHandler.class,
    GlobalExceptionHandler.class
})
class SubmissionControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService jwtTokenService;

    @MockitoBean private SubmissionService submissionService;
    @MockitoBean private UserMapper userMapper;

    @Test
    void createWithoutLoginReturnsUnauthorized() throws Exception {
        mockMvc.perform(
                        post("/api/submissions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"problemId":"2001","language":"cpp","code":"int main(){}"}
                                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    @Test
    void createReturnsStringIdAndPending() throws Exception {
        stubUser(11L, "alice", "user");
        when(submissionService.create(any(), any()))
                .thenReturn(new SubmissionCreateResponse(2137876963605037058L, "PENDING"));

        mockMvc.perform(
                        post("/api/submissions")
                                .header("Authorization", "Bearer " + token(11L, "alice", "user"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"problemId":"2001","language":"cpp","code":"int main(){}"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.submissionId").value("2137876963605037058"))
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void createUnpublishedProblemReturnsNotFound() throws Exception {
        stubUser(11L, "alice", "user");
        when(submissionService.create(any(), any()))
                .thenThrow(new BizException(ErrorCode.NOT_FOUND));

        mockMvc.perform(
                        post("/api/submissions")
                                .header("Authorization", "Bearer " + token(11L, "alice", "user"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"problemId":"9","language":"cpp","code":"int main(){}"}
                                        """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40400));
    }

    @Test
    void createInvalidJsonReturnsBadRequest() throws Exception {
        stubUser(11L, "alice", "user");
        mockMvc.perform(
                        post("/api/submissions")
                                .header("Authorization", "Bearer " + token(11L, "alice", "user"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));
    }

    @Test
    void publicDetailOmitsCodeAndJudgeFields() throws Exception {
        stubUser(12L, "bob", "user");
        SubmissionDetailResponse detail = new SubmissionDetailResponse();
        detail.setId(3001L);
        detail.setProblemId(2001L);
        detail.setProblemTitle("A+B");
        detail.setUserId(1001L);
        detail.setNickname("Alice");
        detail.setLanguage("cpp");
        detail.setStatus("FINISHED");
        detail.setVerdict("WA");
        detail.setAccess("PUBLIC");
        when(submissionService.getDetail(any(), eq(3001L))).thenReturn(detail);

        mockMvc.perform(
                        get("/api/submissions/3001")
                                .header("Authorization", "Bearer " + token(12L, "bob", "user")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("3001"))
                .andExpect(jsonPath("$.data.access").value("PUBLIC"))
                .andExpect(jsonPath("$.data.code").doesNotExist())
                .andExpect(jsonPath("$.data.message").doesNotExist())
                .andExpect(jsonPath("$.data.compileMessage").doesNotExist())
                .andExpect(jsonPath("$.data.failedCaseSeq").doesNotExist())
                .andExpect(jsonPath("$.data.judgeInfo").doesNotExist());
    }

    @Test
    void ownerDetailOmitsAdminOnlyFields() throws Exception {
        stubUser(1001L, "alice", "user");
        SubmissionDetailResponse detail = new SubmissionDetailResponse();
        detail.setId(3001L);
        detail.setAccess("OWNER");
        detail.setCode("int main(){}");
        detail.setMessage("输出与期望不一致");
        when(submissionService.getDetail(any(), eq(3001L))).thenReturn(detail);

        mockMvc.perform(
                        get("/api/submissions/3001")
                                .header("Authorization", "Bearer " + token(1001L, "alice", "user")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.access").value("OWNER"))
                .andExpect(jsonPath("$.data.code").value("int main(){}"))
                .andExpect(jsonPath("$.data.failedCaseSeq").doesNotExist())
                .andExpect(jsonPath("$.data.retryCount").doesNotExist())
                .andExpect(jsonPath("$.data.judgeInfo").doesNotExist());
    }

    @Test
    void invalidDetailIdReturnsBadRequest() throws Exception {
        stubUser(11L, "alice", "user");
        mockMvc.perform(
                        get("/api/submissions/not-a-number")
                                .header("Authorization", "Bearer " + token(11L, "alice", "user")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));
    }

    private void stubUser(Long id, String username, String role) {
        when(userMapper.selectById(id)).thenReturn(activeUser(id, username, role));
    }

    private String token(Long id, String username, String role) {
        return jwtTokenService.issueAccessToken(activeUser(id, username, role));
    }

    private static UserEntity activeUser(Long id, String username, String role) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setUsername(username);
        user.setNickname(username);
        user.setRole(role);
        user.setStatus("active");
        user.setDeleted(0);
        return user;
    }
}
