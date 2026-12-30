package com.ojjudge.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.api.config.JwtConfig;
import com.ojjudge.api.config.SecurityConfig;
import com.ojjudge.api.dto.AdminSubmissionListItem;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.RestAccessDeniedHandler;
import com.ojjudge.api.security.RestAuthEntryPoint;
import com.ojjudge.api.service.JwtTokenService;
import com.ojjudge.api.service.SubmissionService;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.web.GlobalExceptionHandler;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 管理端提交列表的 401 / 403 与成功分页。
 *
 * @author jacobzp
 */
@WebMvcTest(AdminSubmissionController.class)
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    JwtTokenService.class,
    RestAuthEntryPoint.class,
    RestAccessDeniedHandler.class,
    GlobalExceptionHandler.class
})
class AdminSubmissionControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService jwtTokenService;

    @MockitoBean private SubmissionService submissionService;
    @MockitoBean private UserMapper userMapper;

    @Test
    void listWithoutLoginReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/submissions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    @Test
    void userAccessingAdminListReturnsForbidden() throws Exception {
        when(userMapper.selectById(11L)).thenReturn(activeUser(11L, "alice", "user"));
        String token = jwtTokenService.issueAccessToken(activeUser(11L, "alice", "user"));

        mockMvc.perform(get("/api/admin/submissions").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300));
    }

    @Test
    void adminListReturnsPage() throws Exception {
        when(userMapper.selectById(1L)).thenReturn(activeUser(1L, "admin", "admin"));
        when(submissionService.listAdmin(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(
                        PageResult.of(
                                List.of(
                                        new AdminSubmissionListItem(
                                                3001L,
                                                2001L,
                                                "A+B",
                                                1001L,
                                                "alice",
                                                "Alice",
                                                "cpp",
                                                "FINISHED",
                                                "AC",
                                                3,
                                                3584,
                                                null,
                                                0,
                                                LocalDateTime.of(2026, 12, 30, 18, 0),
                                                LocalDateTime.of(2026, 12, 30, 18, 0, 2))),
                                1,
                                1,
                                20));
        String token = jwtTokenService.issueAccessToken(activeUser(1L, "admin", "admin"));

        mockMvc.perform(get("/api/admin/submissions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.list[0].id").value("3001"))
                .andExpect(jsonPath("$.data.list[0].username").value("alice"));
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
