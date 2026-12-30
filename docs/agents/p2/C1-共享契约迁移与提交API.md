# C1 共享契约、迁移与提交 API

## 目标

交出三个服务共用的判题契约，落地提交表与通过记录表，实现提交、查询、可见性和 API 侧统计口径。

明确不做：调用沙箱、改 Worker / Sandbox、写前端、做限流、建 `admin_audit_log`、改已执行迁移、改 `SecurityConfig`。

## 开发任务

1. T1：在 `oj-judge-common` 增加共享枚举、队列常量、大小上限、`JudgeInfo` 与沙箱协议对象；`GlobalExceptionHandler` 把无法解析的 JSON 和类型不匹配参数映射为 400 / 40000。
2. T4：追加 V5 / V6，实现 `POST /api/submissions` 落库与入队，以及提交详情查询。
3. T10 API 侧：真实通过率、用例大小校验、计数列防覆盖。
4. T11：我的提交、全站提交、详情可见性按最终规则裁剪。

## 开发过程

T1 已完成，详见下文「结果」。后续任务完成后继续补写。

## 结果

### T1 共享契约

`oj-judge-common` 新增：

| 类型 | 路径 |
| --- | --- |
| `JudgeLanguage` | `enums/JudgeLanguage.java`，常量名即对外编码 `cpp` / `java` / `python` / `go` |
| `SubmissionStatus` | `enums/SubmissionStatus.java` |
| `Verdict` | `enums/Verdict.java` |
| `CaseExecStatus` | `sandbox/CaseExecStatus.java` |
| `JudgeStreams` | `judge/JudgeStreams.java` |
| `JudgeLimits` | `judge/JudgeLimits.java` |
| `JudgeInfo` | `judge/JudgeInfo.java`，内含 `JudgeCaseInfo` |
| 沙箱协议 | `sandbox/ExecuteRequest`、`ExecuteCase`、`ExecuteResponse`、`CompileResult`、`CaseExecResult` |

`GlobalExceptionHandler` 新增对 `HttpMessageNotReadableException`、`MethodArgumentTypeMismatchException` 的处理，返回 HTTP 400 / `40000`，日志和响应都不回显原始内容。

## 改动文件

T1：

- `oj-judge-server/oj-judge-common/src/main/java/com/ojjudge/common/enums/*`
- `oj-judge-server/oj-judge-common/src/main/java/com/ojjudge/common/judge/*`
- `oj-judge-server/oj-judge-common/src/main/java/com/ojjudge/common/sandbox/*`
- `oj-judge-server/oj-judge-common/src/main/java/com/ojjudge/common/web/GlobalExceptionHandler.java`
- `oj-judge-server/oj-judge-common/src/test/java/com/ojjudge/common/**`
- `docs/agents/p2/00-范围梳理与分工.md`
- 本文

## 与设计文档差异

- P2 §3.1 把 `CaseExecStatus` 放在 `sandbox/`，§3.3 把它列为共享枚举。实现按目录树放在 `sandbox` 包。
- `oj-judge-common` 没有 Jackson 依赖。`JudgeLanguage` 使用小写枚举常量名，默认 JSON 序列化即为 `cpp` 等对外编码，无需 `@JsonValue`。
- 目录树未列出 `JudgeCaseInfo`，作为 `JudgeInfo` 的嵌套 record 实现。

## 自测结果

```text
mvn -f oj-judge-server/pom.xml -pl oj-judge-common -am test
```

Tests run: 11, Failures: 0。覆盖枚举解析、协议 `toString()` 脱敏、Stream / 上限常量、无法解析 JSON 与类型不匹配返回 400。

## 遗留问题

T4 / T10 / T11 尚未实现。

## 下游接口

C2 / C3 请直接依赖本次提交中的 common 契约，不要另起字段名。

- 语言：`JudgeLanguage.cpp` 等，JSON 为小写
- 状态 / 结论 / 用例执行状态：枚举常量名
- Stream：`JudgeStreams.STREAM` = `oj:judge:stream`，组 `oj-judge-workers`，字段 `submissionId`、`traceId`
- 死信：`oj:judge:dlq`
- 沙箱请求：`ExecuteRequest(submissionId, language, code, timeLimitMs, memoryLimitKb, cases)`
- 沙箱成功响应：`ExecuteResponse(compile, results)`，根 JSON，不走 `Result` 信封
- 失败仍走 `Result`：400 / 401 / 503 / 500
- 协议对象 `toString()` 不含代码、用例输入和程序输出
