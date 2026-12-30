package com.ojjudge.worker.sandbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteRequest;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.worker.config.InternalProperties;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * 用 JDK {@link HttpServer} 模拟沙箱，覆盖成功根 JSON 与 4xx / 5xx 分类。
 *
 * @author jacobzp
 */
class SandboxClientTest {

    private HttpServer server;
    private SandboxClient client;
    private final AtomicReference<String> lastToken = new AtomicReference<>();
    private final AtomicReference<String> lastTrace = new AtomicReference<>();
    private volatile int status = 200;
    private volatile String responseBody =
            """
            {"compile":{"success":true,"message":""},"results":[{"seq":1,"status":"OK","stdout":"3\\n","stderr":"","timeUsedMs":3,"memoryUsedKb":3584,"exitCode":0}]}
            """;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/internal/execute",
                exchange -> {
                    lastToken.set(exchange.getRequestHeaders().getFirst("X-Internal-Token"));
                    lastTrace.set(exchange.getRequestHeaders().getFirst("X-Trace-Id"));
                    byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(status, body.length);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(body);
                    }
                });
        server.start();
        InternalProperties internal = new InternalProperties();
        internal.setToken("test-internal-token");
        RestClient restClient =
                RestClient.builder()
                        .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                        .build();
        client = new SandboxClient(restClient, internal, JsonMapper.builder().build());
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void successReadsRootJsonAndSendsInternalHeaders() {
        ExecuteResponse response = client.execute(sampleRequest(), "trace-1");
        assertTrue(response.compile().success());
        assertEquals(1, response.results().size());
        assertEquals("3\n", response.results().get(0).stdout());
        assertEquals("test-internal-token", lastToken.get());
        assertEquals("trace-1", lastTrace.get());
    }

    @Test
    void badRequestAndUnauthorizedAreNotRetryable() {
        status = 400;
        responseBody = "{\"code\":40000,\"message\":\"参数错误\",\"data\":null}";
        SandboxCallException badRequest =
                assertThrows(
                        SandboxCallException.class, () -> client.execute(sampleRequest(), "t"));
        assertFalse(badRequest.isRetryable());
        assertEquals("SANDBOX_BAD_REQUEST", badRequest.getReason());

        status = 401;
        SandboxCallException unauthorized =
                assertThrows(
                        SandboxCallException.class, () -> client.execute(sampleRequest(), "t"));
        assertFalse(unauthorized.isRetryable());
        assertEquals("SANDBOX_UNAUTHORIZED", unauthorized.getReason());
    }

    @Test
    void otherClientErrorsAreNotRetryableAndServerErrorsAre() {
        status = 404;
        responseBody = "{\"code\":40400,\"message\":\"missing\",\"data\":null}";
        SandboxCallException notFound =
                assertThrows(
                        SandboxCallException.class, () -> client.execute(sampleRequest(), "t"));
        assertFalse(notFound.isRetryable());

        status = 503;
        responseBody = "{\"code\":50010,\"message\":\"判题服务暂不可用\",\"data\":null}";
        SandboxCallException unavailable =
                assertThrows(
                        SandboxCallException.class, () -> client.execute(sampleRequest(), "t"));
        assertTrue(unavailable.isRetryable());
        assertEquals("SANDBOX_UNAVAILABLE", unavailable.getReason());
    }

    @Test
    void invalidSuccessBodyIsRetryable() {
        status = 200;
        responseBody = "not-json";
        SandboxCallException invalid =
                assertThrows(
                        SandboxCallException.class, () -> client.execute(sampleRequest(), "t"));
        assertTrue(invalid.isRetryable());
        assertEquals("SANDBOX_BAD_RESPONSE", invalid.getReason());
    }

    private static ExecuteRequest sampleRequest() {
        return new ExecuteRequest(
                "3001",
                JudgeLanguage.cpp,
                "int main(){}",
                1000,
                262144,
                List.of(new ExecuteCase(1, "1 2\n", 1048576)));
    }
}
