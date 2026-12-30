package com.ojjudge.sandbox.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.sandbox.docker.DockerProbe;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link HealthController} 测试：注入模拟 {@link DockerProbe}，默认不连接 Docker。
 *
 * @author jacobzp
 */
@SpringBootTest(
        properties = {
            "spring.task.scheduling.enabled=false",
            "sandbox.instance-id=unit",
            "sandbox.volume=oj-judge-sandbox-work-unit"
        })
@AutoConfigureMockMvc
class HealthControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private DockerProbe dockerProbe;

    @Test
    void healthReturnsUpWithMockedDockerProbe() throws Exception {
        when(dockerProbe.probe()).thenReturn("UP");
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("oj-judge-sandbox"))
                .andExpect(jsonPath("$.docker").value("UP"))
                .andExpect(jsonPath("$.code").doesNotExist())
                .andExpect(header().exists("X-Trace-Id"));
    }

    @Test
    void healthReportsImageMissing() throws Exception {
        when(dockerProbe.probe()).thenReturn("IMAGE_MISSING");
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.docker").value("IMAGE_MISSING"));
    }
}
