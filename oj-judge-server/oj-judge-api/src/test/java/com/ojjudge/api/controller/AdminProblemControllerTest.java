package com.ojjudge.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.api.config.JwtConfig;
import com.ojjudge.api.config.SecurityConfig;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.RestAccessDeniedHandler;
import com.ojjudge.api.security.RestAuthEntryPoint;
import com.ojjudge.api.service.AdminProblemService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 管理端题目接口在未登录时由过滤链返回 401 信封。
 *
 * @author jacobzp
 */
@WebMvcTest(AdminProblemController.class)
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    RestAuthEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AdminProblemControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private AdminProblemService adminProblemService;
    @MockitoBean private UserMapper userMapper;

    @Test
    void listWithoutLoginReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/problems"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    @Test
    void createWithoutLoginReturnsUnauthorized() throws Exception {
        mockMvc.perform(
                        post("/api/admin/problems")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"title":"A+B","difficulty":"easy","statementMd":"求两数之和"}
                                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }
}
