# C1 共享契约、迁移与提交 API

## 目标

交出三个服务共用的判题契约，落地提交表与通过记录表，实现提交、查询、可见性和 API 侧统计口径。

明确不做：调用沙箱、改 Worker / Sandbox、写前端、做限流、建 `admin_audit_log`、改已执行迁移、改 `SecurityConfig`。

## 开发任务

1. T1：在 `oj-judge-common` 增加共享枚举、队列常量、大小上限、`JudgeInfo` 与沙箱协议对象；`GlobalExceptionHandler` 把无法解析的 JSON 和类型不匹配参数映射为 400 / 40000。
2. T4：追加 V5 / V6，实现 `POST /api/submissions` 落库与入队，以及提交详情查询。
3. T10 API 侧：真实通过率、用例大小校验、计数列防覆盖。
4. T11：我的提交、全站提交、详情可见性按最终规则裁剪。按任务要求直接实现最终可见性，不停留在 M3「他人一律 404」。

## 开发过程

1. 阅读分工、P2 详细文档与现有 common / API 代码。确认 Flyway 停在 V4，提交相关表和接口尚不存在。
2. 先完成 T1 并单独提交推送，供 C2 引用。`oj-judge-common` 无 Jackson 依赖，因此 `JudgeLanguage` 使用小写枚举常量名。
3. 追加 V5 / V6，实现提交落库、`dispatch_at = NOW(3) + 60s`、事务提交后 `XADD`。入队失败只记 WARN。
4. 详情接口直接按 §6.3 最终规则裁剪：`PUBLIC` / `OWNER` / `ADMIN`，不可见字段从 JSON 省略。
5. 实现我的提交与管理端全站提交筛选分页；列表不读取 `code` 和 `judge_info`。题目标题和用户信息用 JDBC 查询，包含已下架和已逻辑删除记录。
6. `acceptRate` 改为 `double`；计数列加 `FieldStrategy.NEVER`；用例保存增加 8MB / 32MB 校验。
7. API 默认 `MYSQL_PORT` 改为 3306，`INTERNAL_TOKEN` 默认值与告警按 P2 统一。本机联调用 `MYSQL_PORT=3307` 启动 API，Flyway 执行到 V6，并完成接口验收。
8. 发现 P2 §10.2 仍写着 API 默认端口 3307，已局部回写为当前口径。

## 结果

### 接口

| 方法 | 路径 | 鉴权 |
| --- | --- | --- |
| POST | `/api/submissions` | 登录 |
| GET | `/api/submissions` | 登录，仅本人 |
| GET | `/api/submissions/{id}` | 登录，按 access 裁剪 |
| GET | `/api/admin/submissions` | 管理员 |

成功创建返回 `{ "submissionId": "<字符串>", "status": "PENDING" }`。

### 表

- `submission`：字段与索引按 P2 §4.1，含 `dispatch_at`、`claimed_at`、`lease_token`
- `problem_accept`：`(user_id, problem_id)` 主键。API 不建实体，由 Worker 写入

## 改动文件

T1 已在提交 `P2-T1 新增判题共享契约` 入库。

本次新增：

- `oj-judge-server/oj-judge-api/src/main/resources/db/migration/V5__submission.sql`
- `oj-judge-server/oj-judge-api/src/main/resources/db/migration/V6__problem_accept.sql`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/controller/SubmissionController.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/controller/AdminSubmissionController.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/service/SubmissionService.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/service/SubmissionRules.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/service/SubmissionMappings.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/service/JudgeQueueProducer.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/entity/SubmissionEntity.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/mapper/SubmissionMapper.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/dto/Submission*.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/dto/AdminSubmissionListItem.java`
- 对应测试

本次修改：

- `ProblemRules.java`、`ProblemMappings.java`、三个 `acceptRate` DTO
- `ProblemEntity.java`、`UserEntity.java` 计数列 `FieldStrategy.NEVER`
- `AdminProblemService.java` 用例大小校验
- `application-api.yml`、`DefaultSecretWarning.java`、`logback-spring.xml`
- `docs/p2-沙箱与判题详细开发文档.md` §10.2 与修订记录
- 本文

未改：Worker、Sandbox、前端、Compose、`SecurityConfig`、已执行的 V1–V4、C2 正在修改的文件。

## 与设计文档差异

- 详情可见性直接按 T11 / §6.3 最终规则实现，未做 M3「他人一律 404」的临时限制。
- `JudgeLanguage` 使用小写枚举常量名，见 T1 说明。
- `CaseExecStatus` 放在 `sandbox` 包，与 §3.1 目录树一致。
- 列表查询题目标题、用户名时绕过 MyBatis-Plus 逻辑删除，以返回已删除题目的历史标题。
- P2 §10.2 原文仍描述 API 默认端口 3307，已回写为 3306。

## 自测结果

```text
mvn -f oj-judge-server/pom.xml -pl oj-judge-common -am test
mvn -f oj-judge-server/pom.xml -pl oj-judge-api -am test
```

- common：11 通过
- api：51 通过

本机以 `MYSQL_PORT=3307` 启动 API 后：

- Flyway 从 V4 迁移到 V6，存在 `submission`、`problem_accept`
- 未登录提交 401；向不存在题目提交 404；空白代码与非法 JSON 为 400
- 提交立即返回字符串 `submissionId` 和 `PENDING`；数字形式 `problemId` 可用
- Redis Stream `oj:judge:stream` 写入 `submissionId`、`traceId`
- 本人详情 `access=OWNER` 含 `code`，不含 `judgeInfo` / `failedCaseSeq`
- 他人详情 `access=PUBLIC`，无 `code` / `message`
- 管理员详情 `access=ADMIN` 含 `code`
- 我的提交列表只含本人记录；非法 `status=pending` 返回 400
- 普通用户访问 `/api/admin/submissions` 返回 403；管理员可按 `username` 精确筛选
- 公开题目详情 `acceptRate` 为数值 `0.0`（尚无 FINISHED 提交）

未打印密钥。验收后已停止本机 API 进程。Worker 仍是空消费者，提交会保持 `PENDING`，符合 C3 尚未接入的现状。

## 遗留问题

- 判题结果、统计累加和 `FAILED` / `SE` 由 C3 写入。在此之前列表结论为空，通过率保持 0。
- 本机 `.env` 的 `MYSQL_PORT=3306` 仍不适合宿主机进程，启动 API 必须改为 3307。
- Compose API 容器未重建。C7 联调前需要重新构建并拉起 API，Flyway 已在本机进程执行过，容器启动时应显示已是 V6。
- `docs/api.md` 仍写 P1 的 `acceptRate` 固定 0，留给 C7 收口。
- 开发占位 `JWT_SECRET`、`INTERNAL_TOKEN`、管理员口令仍会打 WARN。

## 下游接口

### 给 C2

继续使用 T1 契约，无需等待本次 API 提交。不要改 common。

### 给 C3

- 表：`submission`、`problem_accept`。不要改表结构。
- 领取条件建议：`status='PENDING'` 或租约过期的 `JUDGING`。回写必须带 `lease_token`。
- `dispatch_at` / `claimed_at` 一律用数据库 `NOW(3)`。API 插入后把 `dispatch_at` 设为 `NOW(3)+60s`。
- Stream：`oj:judge:stream`，字段 `submissionId`、`traceId`，字符串。消费组 `oj-judge-workers`。
- 入队失败时记录仍在库中，到期后由补偿任务投递。
- 统计 SQL 按 P2 §8.4。`SE` / `FAILED` 不增加提交数。判题不要改 `problem.updated_at`。
- API 侧计数列已设 `FieldStrategy.NEVER`，管理端 `updateById` 不会覆盖 Worker 累加值。插入题目 / 用户时计数仍会写入初始 0。
- `judge_info` 结构为 `JudgeInfo`：`timeLimitMs`、`memoryLimitKb`、`totalCases`、`compileMessage`、`cases[{seq,verdict,timeUsedMs,memoryUsedKb}]`。禁止写入用例内容和程序输出。
- `submission.message` 最长 512。`lease_token` 不出现在任何 API 中。

### 给 C4

- `POST /api/submissions` body：`problemId`（字符串，也接受数字）、`language`、`code`
- 成功 `data.submissionId` 为字符串，`data.status` 为 `PENDING`
- 列表：`GET /api/submissions?page&pageSize&problemId&status&language&verdict`，排序 `created_at DESC, id DESC`
- 列表项：`id`、`problemId`、`problemTitle`、`language`、`status`、`verdict`、`timeUsedMs`、`memoryUsedKb`、`createdAt`
- 详情 `access`：`PUBLIC` / `OWNER` / `ADMIN`。管理员查看自己的提交时也是 `ADMIN`
- 他人无 `code`、`message`、`compileMessage`；本人无 `failedCaseSeq`、`retryCount`、`judgeInfo`；管理员可见全部
- 管理端列表额外字段：`userId`、`username`、`nickname`、`failedCaseSeq`、`retryCount`、`judgedAt`；筛选增加 `userId`、`username`（精确匹配）
- 雪花 ID 全部字符串。`acceptRate` 为 0 到 1 的小数，例如 `0.3333`
- 不可见字段从 JSON 省略，不要依赖 `null`

### 配置

- API 默认 `MYSQL_PORT=3306`，`INTERNAL_TOKEN` 默认 `dev_internal_token_change_me`
- 本机进程：`MYSQL_PORT=3307`
- 日志格式已包含 `submissionId` MDC
