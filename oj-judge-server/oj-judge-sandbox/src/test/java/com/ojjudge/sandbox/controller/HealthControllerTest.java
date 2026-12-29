package com.ojjudge.sandbox.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link HealthController} 的集成测试：校验 P0 健康响应字段与 TraceId 响应头。
 *
 * @author jacobzp
 */
@SpringBootTest
@AutoConfigureMockMvc
class HealthControllerTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void healthReturnsUpWithoutCheckingDocker() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("oj-judge-sandbox"))
                .andExpect(jsonPath("$.docker").value("NOT_CHECKED"))
                .andExpect(jsonPath("$.code").doesNotExist())
                .andExpect(header().exists("X-Trace-Id"));
    }
}
