package com.ojjudge.worker.sandbox;

import com.ojjudge.common.sandbox.ExecuteRequest;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.common.web.TraceIdFilter;
import com.ojjudge.worker.config.InternalProperties;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

/**
 * 调用 {@code POST /internal/execute}。HTTP 200 解析根 JSON，其余状态按可重试或不可重试分类。不记录请求体和程序输出。
 *
 * @author jacobzp
 */
@Component
public class SandboxClient {

    static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    private static final Logger log = LoggerFactory.getLogger(SandboxClient.class);

    private final RestClient restClient;
    private final InternalProperties internalProperties;
    private final ObjectMapper objectMapper;

    public SandboxClient(
            RestClient sandboxRestClient,
            InternalProperties internalProperties,
            ObjectMapper objectMapper) {
        this.restClient = sandboxRestClient;
        this.internalProperties = internalProperties;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行一次沙箱请求。
     *
     * @param request 执行请求
     * @param traceId 链路 ID
     * @return 成功时的根 JSON
     */
    public ExecuteResponse execute(ExecuteRequest request, String traceId) {
        long started = System.nanoTime();
        try {
            ExecuteResponse response =
                    restClient
                            .post()
                            .uri("/internal/execute")
                            .contentType(MediaType.APPLICATION_JSON)
                            .header(INTERNAL_TOKEN_HEADER, internalProperties.getToken())
                            .header(TraceIdFilter.HEADER_NAME, traceId == null ? "" : traceId)
                            .body(request)
                            .exchange((httpRequest, httpResponse) -> {
                                int status = httpResponse.getStatusCode().value();
                                byte[] body = httpResponse.getBody().readAllBytes();
                                if (status == 200) {
                                    return parseSuccess(body);
                                }
                                throw classifyFailure(status);
                            });
            long elapsedMs = (System.nanoTime() - started) / 1_000_000L;
            log.info(
                    "Sandbox returned compileSuccess={} resultCount={} elapsedMs={}",
                    response.compile() == null ? null : response.compile().success(),
                    response.results() == null ? 0 : response.results().size(),
                    elapsedMs);
            return response;
        } catch (SandboxCallException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new SandboxCallException(
                    true, "SANDBOX_UNAVAILABLE", "sandbox request failed", ex);
        }
    }

    private ExecuteResponse parseSuccess(byte[] body) {
        try {
            ExecuteResponse response =
                    objectMapper.readValue(
                            new String(body, StandardCharsets.UTF_8), ExecuteResponse.class);
            if (response == null) {
                throw new SandboxCallException(true, "SANDBOX_BAD_RESPONSE", "empty sandbox body");
            }
            return response;
        } catch (SandboxCallException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new SandboxCallException(
                    true, "SANDBOX_BAD_RESPONSE", "sandbox body is not valid JSON", ex);
        }
    }

    private static SandboxCallException classifyFailure(int status) {
        if (status == 400) {
            return new SandboxCallException(
                    false, "SANDBOX_BAD_REQUEST", "sandbox rejected request");
        }
        if (status == 401) {
            return new SandboxCallException(false, "SANDBOX_UNAUTHORIZED", "sandbox unauthorized");
        }
        if (status >= 400 && status < 500) {
            return new SandboxCallException(
                    false, "SANDBOX_CLIENT_ERROR", "sandbox returned " + status);
        }
        return new SandboxCallException(true, "SANDBOX_UNAVAILABLE", "sandbox returned " + status);
    }
}
