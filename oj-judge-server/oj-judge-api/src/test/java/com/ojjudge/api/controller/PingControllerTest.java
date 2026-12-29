package com.ojjudge.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.api.config.JwtConfig;
import com.ojjudge.api.config.SecurityConfig;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.RestAccessDeniedHandler;
import com.ojjudge.api.security.RestAuthEntryPoint;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link PingController} 的 Web 层测试：校验统一成功信封，且 Ping 无需登录。
 *
 * @author jacobzp
 */
@WebMvcTest(PingController.class)
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    RestAuthEntryPoint.class,
    RestAccessDeniedHandler.class
})
class PingControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private UserMapper userMapper;

    @Test
    void pingReturnsUnifiedSuccessEnvelope() throws Exception {
        mockMvc.perform(get("/api/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("ok"))
                .andExpect(jsonPath("$.data.service").value("oj-judge-api"))
                .andExpect(jsonPath("$.data.profile").isNotEmpty())
                .andExpect(jsonPath("$.data.time").isNotEmpty());
    }
}
