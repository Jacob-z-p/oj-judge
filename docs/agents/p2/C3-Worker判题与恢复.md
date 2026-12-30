# C3 Worker 判题与恢复

## 目标

实现判题 Worker 的最终形态：消费 Redis Stream、条件领取、调用沙箱、输出比对、事务回写结果与统计，以及重试、死信、补偿投递、租约回收和未确认消息接管。

明确不做：业务 HTTP 接口、MyBatis-Plus、Flyway、修改 common / API / 沙箱 / 前端、记录运行期 `stderr`、使用 Redis 8.2 的 `acknowledgeAndDelete`、第二期能力。

## 开发任务

1. T5：消费循环、条件领取、沙箱客户端、响应校验、输出规范化、判定和结果回写。
2. T8 Worker 侧：可重试 / 不可重试分类、退避重试、死信、三项恢复任务。
3. T10 Worker 侧：按 §8.4 在同一事务内累加题目与用户统计，首次 AC 写入 `problem_accept`。
4. 启动校验、`judge.enabled`、MDC、删除骨架日志。用模拟沙箱自测，不依赖尚未提交的真实沙箱。

## 开发过程

1. 阅读分工、C1 过程文档、P2 详细文档第 2.4、4、5.1、5.3、7、8、10.2、11.2 节，以及 common 契约和 V5 / V6。确认 `ExecuteRequest.language` 为小写枚举，`JudgeInfo` 使用 `JudgeCaseInfo`，`JudgeLimits` 未提供 `outputLimitFor` 与 `truncate`。
2. 为 Worker 增加 `spring-boot-starter-restclient` 与测试依赖，按 §10.2 补齐配置。`INTERNAL_TOKEN` 空白或读超时不小于租约时拒绝启动。
3. 实现消费循环：先取并发许可再 `XREADGROUP`，确认与删除分开调用。领取仅匹配 `PENDING`，回写带 `lease_token`。
4. 用 JDK `HttpClient` 调沙箱。HTTP 200 解析根 JSON，其余按状态码分类。调用期间不持有数据库事务。
5. 实现规范化、判定顺序、`judge_info` 回写和 §8.4 统计事务。`FAILED` / `SE` 不累加提交数，判题不改 `problem.updated_at`。
6. 实现重试、死信和三项恢复任务。补偿投递生成新的 32 位 `traceId`；接管未确认消息先取许可再交给执行线程池。
7. 默认 `mvn test` 使用 Mockito 与 JDK `HttpServer` 模拟沙箱。进程级自测使用独立 MySQL `13307`、Redis `16379`、Worker `18081` 和模拟沙箱 `18090`，避免消费共享库中的提交，也未停止 Compose 中的旧 Worker / Sandbox。
8. 模拟沙箱路径通过后，C2 已提交真实沙箱。随后用独立实例 `c3it`、工作卷 `oj-judge-sandbox-work-c3` 和端口 `18090` 启动已提交的沙箱，完成 C++ AC / WA / CE 联调。结束后停止本智能体启动的进程，并删除该实例的辅助容器和工作卷。
9. 发现 §7.5–7.7 原文有歧义，已局部回写为 v1.3。

## 改动文件

新增：

- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/config/*.java`
- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/queue/*.java`
- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/repo/*.java`
- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/sandbox/*.java`
- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/judge/*.java`
- `oj-judge-server/oj-judge-worker/src/test/java/com/ojjudge/worker/**`
- 本文

修改：

- `oj-judge-server/oj-judge-worker/pom.xml`
- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/OjJudgeWorkerApplication.java`
- `oj-judge-server/oj-judge-worker/src/main/resources/application-worker.yml`
- `oj-judge-server/oj-judge-worker/src/main/resources/logback-spring.xml`
- `docs/p2-沙箱与判题详细开发文档.md`（§7.5–7.7 与修订记录）

删除：

- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/WorkerSkeletonLogger.java`

未改：common、API、沙箱、前端、Compose、迁移脚本、`AGENTS.md`、`.env`。

## 结果

- Worker 消费 `oj:judge:stream` / `oj-judge-workers`，字段 `submissionId`、`traceId`。
- 领取 SQL 仅更新 `PENDING`。离开 `JUDGING` 时清空 `lease_token`。
- 沙箱成功读根 JSON，失败读 `Result`；请求头带 `X-Internal-Token` 与 `X-Trace-Id`。
- 八种结论均可由模拟沙箱路径写出。AC 的 `message` 为 NULL。CE 的 `judge_info.cases` 为空数组。
- 最多执行 3 次。最终 `FAILED` / `SE` 后写 `oj:judge:dlq`。
- 统计口径：`FINISHED` 增加提交数，AC 增加 `accept_count`，同一用户同一题 `solved_count` 只加一次。

## 与设计文档差异

- 直接实现最终重试与统计，未做 M3「沙箱失败先置 FAILED」的临时简化。
- common 未提供 `JudgeLimits.outputLimitFor` 与不切开代理对的 `truncate`，改在 Worker 的 `JudgeTexts` 中实现。未改 common。
- common 未提供 `X-Internal-Token` 常量，Worker 内使用与沙箱相同的请求头名。
- `JudgeLanguage.fromCode` 实际返回 `null` 而非 `Optional`，按 common 现状调用。
- 领取条件按 §7.3 只匹配 `PENDING`。过期 `JUDGING` 由租约回收改回 `PENDING` 后再领，没有在领取 SQL 中直接抢过期租约。
- §7.5–7.7 已按实现回写：非 null、其余 4xx 不可重试、退避沿用最后一项、补偿投递新 `traceId`、接管消息先取并发许可。

## 验收情况

对应 Worker 可独立验证的部分：

- 重复投递已完成提交不改变结果和统计
- 模拟沙箱停止或持续 503 时，`retry_count=2`，最终 `FAILED` / `SE`，死信有记录，提交数不增加
- 手工插入到期未入队 `PENDING` 可被补偿执行
- 过期租约回收后提交能进入终态
- 过期 `lease_token` 回写影响 0 行
- 同一用户重复 AC、并发两次 AC，`solved_count` 只加 1
- 判题不改变题目 `updated_at`

真实 C++ AC / WA / CE 已在宿主机沙箱进程上验证。四种语言全量样例、Compose 重建和强杀 Worker 后的跨进程恢复，留给后续集成验收。

## 遇到的问题与处理

- 宿主机 8081 / 8090 仍被 Compose 旧容器占用。自测改用 18081 / 18090，未停止他人容器。
- 共享 MySQL 在 3307。进程级自测使用独立库，避免误消费 C1 已入队的提交。
- 初版模拟沙箱未处理 JDK 客户端的 chunked 请求体，导致误判为沙箱不可用。修正模拟端后主路径通过。该问题只影响自测桩，不影响对真实 Spring 沙箱的调用。
- common 缺少输出上限和截断方法，已在 Worker 内补齐并在过程文档记录，未改冻结模块。

## 自测结果

```text
mvn -f oj-judge-server/pom.xml -pl oj-judge-worker -am test
```

- common：11 通过
- worker：30 通过

独立库进程级自测（模拟沙箱）：

- AC：`FINISHED` / `AC`，`judge_info` 含两用例，题目 `submit_count=1`、`accept_count=1`，用户 `solved_count=1`
- 重复投递已完成提交：结果和统计不变，`problem.updated_at` 不变
- WA / CE：结论、失败用例和编译摘要正确；CE 的 `cases` 为空数组
- 补偿投递：未 `XADD` 的到期 `PENDING` 被执行
- 租约回收：过期 `JUDGING` 经重试后再次 AC，`retry_count=1`
- 模拟沙箱持续失败：两次重试后 `FAILED` / `SE`，死信 `reason=SANDBOX_UNAVAILABLE`，统计不增加
- 同一用户再次 AC：`accept_count` 增加，`solved_count` 仍为 1
- 另一用户并发两次 AC：`solved_count=1`，`submit_count=2`
- Stream 长度为 0，消费组 pending 为 0

真实沙箱联调（`GET /health` 返回 `docker=UP`）：

- C++ A+B 正确代码：`FINISHED` / `AC`，`time_used_ms=2`，`memory_used_kb=1584`
- C++ 减法代码：`FINISHED` / `WA`，`failed_case_seq=1`
- C++ 语法错误：`FINISHED` / `CE`，`results` 为空，摘要含编译输出
- 题目 `submit_count=3`、`accept_count=1`，用户 `solved_count=1`、`submit_count=3`

未打印密钥。自测进程、临时容器、C3 辅助容器和工作卷已清理。

## 遗留问题

- 真实沙箱已验证 C++ AC / WA / CE。TLE / MLE / OLE、其余三种语言和 Docker 故障下的 503 留给后续集成验收。
- Compose 中的 Worker / Sandbox 仍是旧容器，收口时需要重建镜像并挂载 Docker Socket。
- 本机宿主机进程仍需显式 `MYSQL_PORT=3307`。不要把 `.env` 整体导入，以免 `SERVER_PORT=8080` 覆盖 Worker 端口。
- 默认 `INTERNAL_TOKEN` 仍是开发占位值，启动会打 WARN。

## 下游接口

### 给后续集成验收

- 启动：`MYSQL_PORT=3307`，`SANDBOX_BASE_URL=http://localhost:8090`，`INTERNAL_TOKEN` 与沙箱一致。
- 健康检查：`GET http://localhost:8081/actuator/health`
- 依赖 API 已将 Flyway 迁到 V6，且提交后 `XADD` `submissionId`、`traceId`
- 沙箱需提供 `POST /internal/execute`，成功返回根 JSON，失败返回 `Result`，并用 HTTP 状态码区分
- 时限关系保持：沙箱总时限 180 秒 < Worker 读超时 200 秒 < 租约 240 秒

### 配置项

| 配置 | 环境变量 | 默认值 |
| --- | --- | --- |
| `internal.token` | `INTERNAL_TOKEN` | `dev_internal_token_change_me` |
| `sandbox.base-url` | `SANDBOX_BASE_URL` | `http://localhost:8090` |
| `sandbox.connect-timeout` | 无 | `3s` |
| `sandbox.read-timeout` | 无 | `200s` |
| `judge.enabled` | `JUDGE_ENABLED` | `true` |
| `judge.concurrency` | `JUDGE_CONCURRENCY` | `2`，范围 1 到 16 |
| `judge.max-retries` | `JUDGE_MAX_RETRIES` | `2` |
| `judge.retry-backoff` | 无 | `2s,5s` |
| `judge.lease` | 无 | `240s` |
| `judge.redispatch-after` | 无 | `60s` |
| 数据源端口 | `MYSQL_PORT` | 默认 `3306`；本机 Compose 映射时用 `3307` |
| Redis | `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` |
| Worker 端口 | `WORKER_PORT` | `8081` |

`judge.enabled=false` 时不启动消费和恢复任务。`SANDBOX_CONCURRENCY` 不应小于所有 Worker 并发数之和。

### 队列与死信

- Stream：`oj:judge:stream`
- 消费组：`oj-judge-workers`
- 死信：`oj:judge:dlq`，字段 `submissionId`、`reason`、`retryCount`、`failedAt`，近似保留 10000 条

## 提交说明

按功能分批提交并推送到 `origin main`，只包含 Worker、本过程文档，以及本次回写的 P2 文档局部修订。
