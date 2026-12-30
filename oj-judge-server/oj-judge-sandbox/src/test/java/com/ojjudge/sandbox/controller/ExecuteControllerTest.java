package com.ojjudge.sandbox.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.CompileResult;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.sandbox.config.SandboxInternalProperties;
import com.ojjudge.sandbox.docker.DockerProbe;
import com.ojjudge.sandbox.exec.ExecutionService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@code POST /internal/execute} 鉴权与成功响应测试。默认不连接 Docker。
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
class ExecuteControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SandboxInternalProperties internalProperties;

    @MockitoBean private DockerProbe dockerProbe;
    @MockitoBean private ExecutionService executionService;

    @Test
    void missingTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(
                        post("/internal/execute")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    @Test
    void wrongTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(
                        post("/internal/execute")
                                .header("X-Internal-Token", "wrong-token")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40100));
    }

    @Test
    void validTokenReturnsRootJson() throws Exception {
        when(executionService.execute(any()))
                .thenReturn(
                        new ExecuteResponse(
                                new CompileResult(true, ""),
                                List.of(
                                        new CaseExecResult(
                                                1, CaseExecStatus.OK, "3\n", "", 3, 3584, 0))));
        mockMvc.perform(
                        post("/internal/execute")
                                .header("X-Internal-Token", internalProperties.getToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "submissionId": "3001",
                                          "language": "cpp",
                                          "code": "int main(){return 0;}",
                                          "timeLimitMs": 1000,
                                          "memoryLimitKb": 262144,
                                          "cases": [{"seq": 1, "input": "1 2\\n"}]
                                        }
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compile.success").value(true))
                .andExpect(jsonPath("$.results[0].stdout").value("3\n"))
                .andExpect(jsonPath("$.code").doesNotExist());
    }
}
