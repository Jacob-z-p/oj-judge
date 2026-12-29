package com.ojjudge.api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.api.config.JwtConfig;
import com.ojjudge.api.config.SecurityConfig;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.RestAccessDeniedHandler;
import com.ojjudge.api.security.RestAuthEntryPoint;
import com.ojjudge.api.service.AdminUserService;
import com.ojjudge.api.service.AuthService;
import com.ojjudge.api.service.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 认证过滤链的 401 / 403 / 40301 信封测试。
 *
 * @author jacobzp
 */
@WebMvcTest({AuthController.class, AdminUserController.class, PingController.class})
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    JwtTokenService.class,
    RestAuthEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AuthAccessWebTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtTokenService jwtTokenService;

    @MockitoBean private UserMapper userMapper;
    @MockitoBean private AuthService authService;
    @MockitoBean private AdminUserService adminUserService;

    @Test
    void meWithoutTokenReturnsUnauthorizedEnvelope() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100))
                .andExpect(jsonPath("$.message").value("未登录或令牌无效"))
                .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(header().exists("X-Trace-Id"));
    }

    @Test
    void userAccessingAdminApiReturnsForbidden() throws Exception {
        UserEntity user = activeUser(11L, "alice", "user");
        when(userMapper.selectById(11L)).thenReturn(user);
        String token = jwtTokenService.issueAccessToken(user);

        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40300))
                .andExpect(jsonPath("$.message").value("无权限"));
    }

    @Test
    void bannedUserAccessingMeReturnsAccountBanned() throws Exception {
        UserEntity user = activeUser(12L, "bob", "user");
        user.setStatus("banned");
        when(userMapper.selectById(12L)).thenReturn(user);
        String token = jwtTokenService.issueAccessToken(user);

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40301))
                .andExpect(jsonPath("$.message").value("账号已禁用"));
    }

    @Test
    void pingRemainsPublic() throws Exception {
        mockMvc.perform(get("/api/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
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
