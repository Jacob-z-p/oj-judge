# A3 Worker 空服务

## 目标

实现 P0 阶段可启动的 Worker 空服务：瘦 Web + Actuator，端口 8081，健康检查可用。

明确不做：

- Redis Stream 消费组、判题编排、回写结果
- 业务 `@RestController`
- 修改 parent POM、API、Sandbox、前端、Compose、README
- git commit / push

## 改动文件

新增：

- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/OjJudgeWorkerApplication.java`
- `oj-judge-server/oj-judge-worker/src/main/java/com/ojjudge/worker/WorkerSkeletonLogger.java`
- `oj-judge-server/oj-judge-worker/src/main/resources/application.yml`
- `oj-judge-server/oj-judge-worker/src/main/resources/application-worker.yml`
- `oj-judge-server/oj-judge-worker/src/main/resources/logback-spring.xml`
- 本文 `docs/agents/p0/A3-Worker空服务.md`

修改：

- `oj-judge-server/oj-judge-worker/pom.xml`：补齐可运行依赖与 `spring-boot-maven-plugin`
- `docs/p0-工程骨架详细开发文档.md`：仅修订 Worker 相关章节；修订记录记为 v1.5。文档当前版本可能已被其他任务继续递增

删除占位：

- `oj-judge-worker/src/main/java/com/ojjudge/worker/.gitkeep`
- `oj-judge-worker/src/main/resources/.gitkeep`

未改：parent POM、api、sandbox、前端、compose、README。

## 开发过程

1. 阅读基线、P0 详细文档、A0 / A1 过程文档。确认 Worker 使用 `spring-boot-starter-webmvc` + Actuator，P0 不消费队列。
2. 在 `oj-judge-worker` 加入 webmvc、actuator、validation、jdbc、mysql-connector-j、data-redis，并启用 Boot 插件。
3. 编写启动类、骨架日志 `ApplicationRunner`、`application.yml`、`application-worker.yml`、带 `%X{traceId:-}` 的 `logback-spring.xml`。
4. 数据源与 Redis 对齐 `MYSQL_*` / `REDIS_*`，本地默认 `localhost`。预留 `INTERNAL_TOKEN`、`SANDBOX_BASE_URL`、`JUDGE_CONCURRENCY`。
5. 编译打包后本地启动。本机 3306 已被其他 MySQL 占用且无文档账号，自测使用临时容器：MySQL 映射 3307、Redis 映射 6379。
6. 首次启动出现 `jakarta.validation.NoProviderFoundException`。原因是 common 自动注册的 `GlobalExceptionHandler` 引用校验异常类型。补上 `spring-boot-starter-validation` 后告警消失，并回写 P0 文档。

## 与设计文档差异

- P0 第 6.2 节原先未列 `spring-boot-starter-validation`。实现已加入，并回写文档。
- P0 第 6.3 节原先写“`db` 健康项可选”。实现同时配置了数据源与 Redis，健康响应包含 `components.db` 与 `components.redis`，已回写文档。
- `docs/agents/p0/00-范围梳理与分工.md` 裁定第 5 条仍写 `spring-boot-starter-web`。实现按 A1 与 P0 v1.2 使用 `spring-boot-starter-webmvc`。该分工文档未改。

## 自测结果

环境：Windows 11，JDK 21.0.10，Maven 3.9.11。

```text
mvn -f oj-judge-server/pom.xml -pl oj-judge-worker -am spotless:apply package -DskipTests
# BUILD SUCCESS
# 产出可执行 jar：oj-judge-worker/target/oj-judge-worker-0.1.0-SNAPSHOT.jar

mvn -f oj-judge-server/pom.xml -pl oj-judge-worker -am -q spotless:check
# 退出码 0
```

本地启动（自测临时依赖，非正式 Compose）：

```text
MYSQL_HOST=localhost
MYSQL_PORT=3307
MYSQL_USER=oj
MYSQL_PASSWORD=oj_password
REDIS_HOST=localhost
REDIS_PORT=6379
SPRING_PROFILES_ACTIVE=worker
WORKER_PORT=8081
java -jar oj-judge-server/oj-judge-worker/target/oj-judge-worker-0.1.0-SNAPSHOT.jar
```

结果：

- 日志出现 `The following 1 profile is active: "worker"`
- 日志出现 `Worker skeleton started, judge consumer not enabled`
- `GET http://localhost:8081/actuator/health` → HTTP 200，`"status":"UP"`，`components.db.status=UP`，`components.redis.status=UP`
- 响应头含 `X-Trace-Id`；请求日志 pattern 中带有该 traceId
- Redis `KEYS *` 为空，未创建 Stream 消费组
- 本机原有 MySQL80 占用 3306，账号不是文档默认的 `oj` / `oj_password`；默认连 `localhost:3306` 时 `db` 不会 UP。这是环境占用，不是 Worker 配置错误

## 遗留问题

- P0 未编写 Worker 单测；验收以编译与 `/actuator/health` 为准。
- 健康检查 UP 依赖可用的 MySQL 与 Redis。Compose 由 A6 保证先 healthy 再启动 Worker。
- 本机若已有服务占用 3306 / 6379，本地启动需改 `MYSQL_PORT` / `REDIS_PORT`，或先停掉占用进程。
- 队列消费、判题、调用 Sandbox 留给后续阶段。
- 未执行 git commit / push，按本次任务要求留给协调者。

## 下游接口

冻结坐标不变。Worker 只依赖 common。

| 项 | 值 |
| --- | --- |
| 模块 | `oj-judge-worker` |
| 启动类 | `com.ojjudge.worker.OjJudgeWorkerApplication` |
| 默认 Profile | `worker` |
| 端口 | `${WORKER_PORT:8081}` |
| 健康检查 | `GET http://localhost:8081/actuator/health` |
| 可选信息 | `GET http://localhost:8081/actuator/info` |
| 可执行包 | `oj-judge-server/oj-judge-worker/target/oj-judge-worker-0.1.0-SNAPSHOT.jar` |
| 启动日志 | `Worker skeleton started, judge consumer not enabled` |

给 A6：

- 构建上下文使用 `oj-judge-worker` 可执行 jar。
- 容器内设置 `SPRING_PROFILES_ACTIVE=worker`、`WORKER_PORT=8081`、`MYSQL_HOST=mysql`、`REDIS_HOST=redis`，以及与 API 相同的 `MYSQL_USER` / `MYSQL_PASSWORD` / `REDIS_PASSWORD`。
- 健康探测：`http://localhost:8081/actuator/health`。
- `depends_on` 等待 MySQL、Redis healthy。
- 不要向 Worker 注入会覆盖角色的共用 `SPRING_PROFILES_ACTIVE=api`。

给 A7：

- 本地开发：先起 MySQL、Redis，再启动 Worker，然后访问 `http://localhost:8081/actuator/health`，期望 `"status":"UP"`。
- 本地默认 `MYSQL_HOST=localhost`、`REDIS_HOST=localhost`。
- README 可写启动命令：在 `oj-judge-server` 完成打包后运行 Worker jar，或使用 `mvn -pl oj-judge-worker -am spring-boot:run`。
- P0 Worker 不消费队列，README 不要写成已经开始判题。
