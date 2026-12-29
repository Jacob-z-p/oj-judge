package com.ojjudge.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.api.config.JwtConfig;
import com.ojjudge.api.config.SecurityConfig;
import com.ojjudge.api.dto.ProblemPublicDetailResponse;
import com.ojjudge.api.dto.ProblemPublicListItem;
import com.ojjudge.api.dto.ProblemSampleResponse;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.RestAccessDeniedHandler;
import com.ojjudge.api.security.RestAuthEntryPoint;
import com.ojjudge.api.service.ProblemService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.web.GlobalExceptionHandler;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 公开题目接口的 Web 层测试：统一信封、分页字段和未发布题 404。
 *
 * @author jacobzp
 */
@WebMvcTest(ProblemController.class)
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    RestAuthEntryPoint.class,
    RestAccessDeniedHandler.class,
    GlobalExceptionHandler.class
})
class ProblemControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ProblemService problemService;
    @MockitoBean private UserMapper userMapper;

    @Test
    void listReturnsPublishedPage() throws Exception {
        when(problemService.listPublic(any(), any(), any(), any(), any()))
                .thenReturn(
                        PageResult.of(
                                List.of(
                                        new ProblemPublicListItem(
                                                2001L, "A+B", "easy", List.of("入门"), 0, 0, 0)),
                                1,
                                1,
                                20));

        mockMvc.perform(get("/api/problems"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.list[0].id").value("2001"))
                .andExpect(jsonPath("$.data.list[0].title").value("A+B"))
                .andExpect(jsonPath("$.data.list[0].acceptRate").value(0))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(20));
    }

    @Test
    void detailHidesAnswerAndAdminFields() throws Exception {
        when(problemService.getPublicDetail(2001L))
                .thenReturn(
                        new ProblemPublicDetailResponse(
                                2001L,
                                "A+B",
                                "a-plus-b",
                                "easy",
                                List.of("入门"),
                                "求两数之和",
                                "两个整数",
                                "一个整数",
                                List.of(new ProblemSampleResponse(1, "1 2\n", "3\n")),
                                1000,
                                262144,
                                List.of("cpp", "java", "python", "go"),
                                0,
                                0,
                                0));

        mockMvc.perform(get("/api/problems/2001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value("2001"))
                .andExpect(jsonPath("$.data.samples[0].input").value("1 2\n"))
                .andExpect(jsonPath("$.data.answerMd").doesNotExist())
                .andExpect(jsonPath("$.data.status").doesNotExist())
                .andExpect(jsonPath("$.data.createdBy").doesNotExist())
                .andExpect(jsonPath("$.data.cases").doesNotExist());
    }

    @Test
    void unpublishedDetailReturnsNotFound() throws Exception {
        when(problemService.getPublicDetail(eq(9L)))
                .thenThrow(new BizException(ErrorCode.NOT_FOUND));

        mockMvc.perform(get("/api/problems/9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40400));
    }
}
