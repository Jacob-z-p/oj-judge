package com.ojjudge.sandbox.controller;

import com.ojjudge.common.sandbox.ExecuteRequest;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.sandbox.exec.ExecutionService;
import org.slf4j.MDC;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内部执行接口。成功返回根 JSON，失败由全局异常处理输出 {@code Result} 信封。
 *
 * @author jacobzp
 */
@RestController
public class ExecuteController {

    public static final String MDC_SUBMISSION_ID = "submissionId";

    private final ExecutionService executionService;

    public ExecuteController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/internal/execute")
    public ExecuteResponse execute(@RequestBody ExecuteRequest request) {
        String submissionId = request == null ? "" : request.submissionId();
        if (submissionId != null && !submissionId.isBlank()) {
            MDC.put(MDC_SUBMISSION_ID, submissionId);
        }
        try {
            return executionService.execute(request);
        } finally {
            MDC.remove(MDC_SUBMISSION_ID);
        }
    }
}
