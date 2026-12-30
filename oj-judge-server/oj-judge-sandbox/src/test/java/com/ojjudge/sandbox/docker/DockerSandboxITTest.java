package com.ojjudge.sandbox.docker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ojjudge.sandbox.config.SandboxInternalProperties;
import com.ojjudge.sandbox.config.SandboxProperties;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 真实 Docker 下的沙箱集成测试。需设置 {@code OJ_DOCKER_IT=true}。类名以 {@code Test} 结尾，以便默认 Surefire 发现。
 *
 * @author jacobzp
 */
@SpringBootTest(
        properties = {
            "sandbox.instance-id=it",
            "sandbox.volume=oj-judge-sandbox-work-it",
            "spring.task.scheduling.enabled=false"
        })
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "OJ_DOCKER_IT", matches = "true")
class DockerSandboxITTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @Autowired private MockMvc mockMvc;
    @Autowired private SandboxInternalProperties internalProperties;
    @Autowired private SandboxProperties sandboxProperties;
    @Autowired private DockerGateway dockerGateway;
    @Autowired private WorkspaceStore workspaceStore;
    @Autowired private OrphanCleaner orphanCleaner;

    @AfterEach
    void cleanup() {
        orphanCleaner.clean(true);
        workspaceStore.resetHelper();
    }

    @Test
    void healthReportsDockerUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.docker").value("UP"));
    }

    @Test
    void cppAcceptedProgramReturnsStdout() throws Exception {
        JsonNode body =
                execute(
                        "cpp",
                        """
                        #include <cstdio>
                        int main(){int a,b;scanf("%d%d",&a,&b);printf("%d\\n",a+b);return 0;}
                        """,
                        "1 2\n");
        assertTrue(body.path("compile").path("success").asBoolean());
        assertEquals("OK", body.path("results").get(0).path("status").asText());
        assertEquals("3\n", body.path("results").get(0).path("stdout").asText());
        assertTrue(body.path("results").get(0).path("timeUsedMs").asInt() >= 0);
        assertTrue(body.path("results").get(0).path("memoryUsedKb").asInt() > 0);
        assertNoLeftovers();
    }

    @Test
    void cppInfiniteLoopTimesOut() throws Exception {
        JsonNode body = execute("cpp", "int main(){while(1){} }", "");
        assertEquals("TLE", body.path("results").get(0).path("status").asText());
        assertNoLeftovers();
    }

    @Test
    void cppSleepTimesOut() throws Exception {
        JsonNode body =
                execute(
                        "cpp",
                        """
                        #include <unistd.h>
                        int main(){sleep(10);return 0;}
                        """,
                        "");
        assertEquals("TLE", body.path("results").get(0).path("status").asText());
        assertTrue(body.path("results").get(0).path("timeUsedMs").asInt() >= 1000);
        assertNoLeftovers();
    }

    @Test
    void userProgramCannotReachNetwork() throws Exception {
        JsonNode body =
                execute(
                        "cpp",
                        """
                        #include <arpa/inet.h>
                        #include <sys/socket.h>
                        #include <unistd.h>
                        int main(){
                          int fd=socket(AF_INET,SOCK_STREAM,0);
                          sockaddr_in addr{};
                          addr.sin_family=AF_INET;
                          addr.sin_port=htons(80);
                          inet_pton(AF_INET,"1.1.1.1",&addr.sin_addr);
                          int rc=connect(fd,(sockaddr*)&addr,sizeof(addr));
                          return rc==0?0:1;
                        }
                        """,
                        "");
        assertEquals("RE", body.path("results").get(0).path("status").asText());
        assertNoLeftovers();
    }

    @Test
    void executeContainerSeesOnlyCurrentSubpath() throws Exception {
        workspaceStore.ensureHelper();
        String execA = workspaceStore.newExecId();
        String execB = workspaceStore.newExecId();
        workspaceStore.prepare(
                execA,
                com.ojjudge.common.enums.JudgeLanguage.cpp,
                "int main(){return 0;}",
                List.of(new com.ojjudge.common.sandbox.ExecuteCase(1, "A-ONLY", null)));
        workspaceStore.prepare(
                execB,
                com.ojjudge.common.enums.JudgeLanguage.cpp,
                "int main(){return 0;}",
                List.of(new com.ojjudge.common.sandbox.ExecuteCase(1, "B-ONLY", null)));
        String containerId = null;
        try {
            containerId =
                    dockerGateway.createAndStart(
                            new DockerGateway.CreateSpec(
                                    "oj-exec-iso-" + execA,
                                    new String[] {"sleep", "30"},
                                    "/workspace",
                                    dockerGateway.labels(DockerGateway.ROLE_EXEC, "1"),
                                    List.of(
                                            dockerGateway.volumeMount(
                                                    execA + "/box", "/workspace", true),
                                            dockerGateway.volumeMount(execA + "/io", "/io", true)),
                                    64L * 1024 * 1024,
                                    32L,
                                    "rw,nosuid,nodev,noexec,size=16m",
                                    new com.github.dockerjava.api.model.Ulimit[] {
                                        new com.github.dockerjava.api.model.Ulimit(
                                                "nofile", 256L, 256L)
                                    },
                                    true));
            DockerGateway.ExecOutcome listing =
                    dockerGateway.exec(
                            containerId,
                            new String[] {"ls", "-1", "/workspace"},
                            "root",
                            "/workspace",
                            java.time.Duration.ofSeconds(10));
            assertTrue(listing.stdout().contains("main.cpp"));
            DockerGateway.ExecOutcome ioListing =
                    dockerGateway.exec(
                            containerId,
                            new String[] {"ls", "-1", "/io"},
                            "root",
                            "/",
                            java.time.Duration.ofSeconds(10));
            assertTrue(ioListing.stdout().contains("1.in"));
            DockerGateway.ExecOutcome other =
                    dockerGateway.exec(
                            containerId,
                            new String[] {"ls", "-1", "/"},
                            "root",
                            "/",
                            java.time.Duration.ofSeconds(10));
            assertFalse(other.stdout().contains(execB));
            byte[] input = workspaceStore.readIoFile(execA, "1.in", 64);
            assertEquals("A-ONLY", new String(input, StandardCharsets.UTF_8));
            DockerGateway.ExecOutcome cat =
                    dockerGateway.exec(
                            containerId,
                            new String[] {"cat", "/io/1.in"},
                            "root",
                            "/",
                            java.time.Duration.ofSeconds(10));
            assertEquals("A-ONLY", cat.stdout());
            DockerGateway.ExecOutcome parent =
                    dockerGateway.exec(
                            containerId,
                            new String[] {"ls", "-1", "/workspace/.."},
                            "root",
                            "/",
                            java.time.Duration.ofSeconds(10));
            assertFalse(parent.stdout().contains(execB));
            assertFalse(parent.stdout().contains("B-ONLY"));
        } finally {
            dockerGateway.removeContainer(containerId);
            workspaceStore.deleteExecDir(execA);
            workspaceStore.deleteExecDir(execB);
        }
    }

    @Test
    void javaPythonAndGoCanRun() throws Exception {
        JsonNode javaBody =
                execute(
                        "java",
                        """
                        import java.util.Scanner;
                        public class Main {
                          public static void main(String[] args){
                            Scanner sc = new Scanner(System.in);
                            System.out.println(sc.nextInt()+sc.nextInt());
                          }
                        }
                        """,
                        "1 2\n");
        assertEquals("OK", javaBody.path("results").get(0).path("status").asText());
        assertEquals("3\n", javaBody.path("results").get(0).path("stdout").asText());

        JsonNode pyBody = execute("python", "a,b=map(int,input().split())\nprint(a+b)\n", "1 2\n");
        assertEquals("OK", pyBody.path("results").get(0).path("status").asText());
        assertEquals("3\n", pyBody.path("results").get(0).path("stdout").asText());

        JsonNode goBody =
                execute(
                        "go",
                        """
                        package main
                        import "fmt"
                        func main(){ var a,b int; fmt.Scan(&a,&b); fmt.Println(a+b) }
                        """,
                        "1 2\n");
        assertEquals("OK", goBody.path("results").get(0).path("status").asText());
        assertEquals("3\n", goBody.path("results").get(0).path("stdout").asText());
        assertNoLeftovers();
    }

    @Test
    void javaWrongClassNameIsCompileError() throws Exception {
        JsonNode body =
                execute(
                        "java",
                        "public class Hello { public static void main(String[] args){} }",
                        "");
        assertFalse(body.path("compile").path("success").asBoolean());
        assertTrue(body.path("compile").path("message").asText().contains("Main"));
        assertEquals(0, body.path("results").size());
    }

    @Test
    void pythonSyntaxErrorIsCompileError() throws Exception {
        JsonNode body = execute("python", "def (\n", "");
        assertFalse(body.path("compile").path("success").asBoolean());
        assertEquals(0, body.path("results").size());
    }

    @Test
    void goNonMainPackageIsCompileError() throws Exception {
        JsonNode body = execute("go", "package foo\nfunc Hello() {}\n", "");
        assertFalse(body.path("compile").path("success").asBoolean());
        assertEquals(0, body.path("results").size());
        assertTrue(body.path("compile").path("message").asText().contains("编译失败"));
    }

    @Test
    void javaHeapOverflowIsMemoryLimit() throws Exception {
        JsonNode body =
                execute(
                        "java",
                        """
                        public class Main {
                          public static void main(String[] args) {
                            byte[] data = new byte[300 * 1024 * 1024];
                            data[0] = 1;
                            System.out.println(data.length);
                          }
                        }
                        """,
                        "");
        assertTrue(body.path("compile").path("success").asBoolean());
        assertEquals("MLE", body.path("results").get(0).path("status").asText());
        assertTrue(
                body.path("results").get(0).path("stderr").asText().contains("OutOfMemoryError")
                        || body.path("results").get(0).path("memoryUsedKb").asInt() > 0);
        assertNoLeftovers();
    }

    @Test
    void javaRuntimeExceptionIsRuntimeError() throws Exception {
        JsonNode body =
                execute(
                        "java",
                        """
                        public class Main {
                          public static void main(String[] args) {
                            throw new RuntimeException("intentional runtime error");
                          }
                        }
                        """,
                        "");
        assertTrue(body.path("compile").path("success").asBoolean());
        assertEquals("RE", body.path("results").get(0).path("status").asText());
        assertNoLeftovers();
    }

    private JsonNode execute(String language, String code, String input) throws Exception {
        String payload =
                MAPPER.writeValueAsString(
                        Map.of(
                                "submissionId",
                                "3001",
                                "language",
                                language,
                                "code",
                                code,
                                "timeLimitMs",
                                1000,
                                "memoryLimitKb",
                                262144,
                                "cases",
                                List.of(
                                        Map.of(
                                                "seq",
                                                1,
                                                "input",
                                                input,
                                                "outputLimitBytes",
                                                1048576))));
        MvcResult result =
                mockMvc.perform(
                                post("/internal/execute")
                                        .header("X-Internal-Token", internalProperties.getToken())
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(payload))
                        .andExpect(status().isOk())
                        .andReturn();
        return MAPPER.readTree(result.getResponse().getContentAsString());
    }

    private void assertNoLeftovers() {
        boolean leftoverExec =
                dockerGateway.listOwnedContainers().stream()
                        .anyMatch(item ->
                                item.labels() != null
                                        && DockerGateway.ROLE_EXEC.equals(
                                                item.labels().get(DockerGateway.LABEL_ROLE)));
        assertFalse(leftoverExec, "残留执行容器");
        assertTrue(
                workspaceStore.listExecDirs().stream().noneMatch(id -> !id.isBlank()),
                "残留工作目录: " + workspaceStore.listExecDirs());
        assertEquals("oj-judge/runtime:1.0", sandboxProperties.getImage());
    }
}
