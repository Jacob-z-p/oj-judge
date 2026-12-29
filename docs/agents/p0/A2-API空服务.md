# A2 API 空服务

## 目标

在 `oj-judge-server/oj-judge-api` 实现 P0 可启动的 API 空服务：

- 启动类、`application.yml`、`application-api.yml`
- 最小 Security（P0 全放行）
- Flyway `V1__baseline.sql`（不建业务表）
- `GET /api/ping` 返回 `Result.ok`，`data.service=oj-judge-api`
- Actuator health / info，`show-details=always`
- OpenAPI / Swagger UI
- 默认 `JWT_SECRET` / `INTERNAL_TOKEN` 启动 WARN
- `logback-spring.xml` 输出 `%X{traceId}`

明确不做：

- 登录、JWT、题目、提交、Redis Stream、业务表
- 修改 parent POM、worker、sandbox、前端、Compose、README
- git commit / push

## 改动文件

新增：

- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/OjJudgeApiApplication.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/controller/PingController.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/controller/PingResponse.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/config/SecurityConfig.java`
- `oj-judge-server/oj-judge-api/src/main/java/com/ojjudge/api/config/DefaultSecretWarning.java`
- `oj-judge-server/oj-judge-api/src/main/resources/application.yml`
- `oj-judge-server/oj-judge-api/src/main/resources/application-api.yml`
- `oj-judge-server/oj-judge-api/src/main/resources/logback-spring.xml`
- `oj-judge-server/oj-judge-api/src/main/resources/db/migration/V1__baseline.sql`
- `oj-judge-server/oj-judge-api/src/test/java/com/ojjudge/api/controller/PingControllerTest.java`
- `oj-judge-server/oj-judge-api/src/test/java/com/ojjudge/api/config/DefaultSecretWarningTest.java`
- 本文 `docs/agents/p0/A2-API空服务.md`

修改：

- `oj-judge-server/oj-judge-api/pom.xml`：补齐 P0 第 5.1 节依赖、测试 starter、`spring-boot-maven-plugin`
- `docs/p0-工程骨架详细开发文档.md`：Flyway 依赖改为 Boot 4 的 `spring-boot-starter-flyway` + `flyway-mysql`；修订记录记为 v1.3。文档当前版本可能已被其他任务继续递增

删除占位：

- `oj-judge-api/src/main/java/com/ojjudge/api/config/.gitkeep`
- `oj-judge-api/src/main/java/com/ojjudge/api/controller/.gitkeep`
- `oj-judge-api/src/main/resources/db/migration/.gitkeep`
- `oj-judge-api/src/test/java/com/ojjudge/api/.gitkeep`

保留：`mapper/.gitkeep`（P0 无 Mapper 接口）。

未改：parent POM、worker、sandbox、前端、compose、README。

## 开发过程

1. 阅读基线、P0 详细文档、A0 / A1 冻结约定。确认 P0 `/api/**` 可 `permitAll`；health `show-details=always`；不建业务表；本地 `MYSQL_HOST` / `REDIS_HOST` 默认 `localhost`。
2. 核对 Spring Boot 4.2.1：Web 使用 `spring-boot-starter-webmvc`；Flyway 自动配置在 `spring-boot-starter-flyway`，仅加 `flyway-core` 时迁移不会执行。因此 API POM 使用 starter + `flyway-mysql`，并回写 P0 文档。
3. 实现启动类 `com.ojjudge.api.OjJudgeApiApplication`，`@MapperScan("com.ojjudge.api.mapper")`。common 的 Filter / Handler 由自动配置注册，启动类不扫描 `com.ojjudge.common`。
4. 按 P0 第 5.2 节写入配置。数据源与 Redis 仅放在 `application-api.yml`。默认密钥占位为 `CHANGE_ME_IN_ENV`。
5. Security：关闭 CSRF / HTTP Basic / formLogin；文档、健康检查、`/api/**` 及其余路径 P0 均 `permitAll`。
6. Flyway V1 仅 `SELECT 1`，注释说明 P1 从 `V2__user.sql` 开始。
7. Ping 返回 `Result.ok`，`data` 含 `service` / `profile` / `time`。OpenAPI 使用 `@Tag(name = "System")`。
8. 默认密钥检查：值为空或 `CHANGE_ME_IN_ENV` 时打 WARN，不阻塞启动。
9. 编写 Ping 切片测试与默认密钥判定测试，执行 Spotless 与模块测试。
10. 本机 8080 被占用、3306 上的本地 MySQL 无项目账号。自测时使用独立 MySQL（宿主机 3308）和已监听的 Redis 6379，API 临时端口 18080，验证 health / ping / Swagger / Flyway。

## 与设计文档差异

- P0 原文 Flyway 依赖写 `flyway-core` + `flyway-mysql`。Boot 4 必须使用 `spring-boot-starter-flyway`，否则自动配置不生效。已回写 P0 第 2.1、5.1 节。
- Security 在文档建议之外关闭了 HTTP Basic 与 formLogin，避免浏览器弹出默认登录框；放行口径仍为 P0 `permitAll`。
- 引入 Security 后，Boot 仍会打印 generated security password。P0 未要求关闭 `UserDetailsService` 自动配置，P1 上 JWT 链时再收口。
- 空 Mapper 包会有 MyBatis 警告 `No MyBatis mapper was found`，不影响启动。

## 自测结果

环境：Windows 11，JDK 21.0.10，Maven 3.9.11。

```text
mvn -f oj-judge-server/pom.xml -pl oj-judge-api -am spotless:check test
# BUILD SUCCESS
# common Tests run: 4
# api Tests run: 2, Failures: 0

mvn -f oj-judge-server/pom.xml -pl oj-judge-api -am -DskipTests package
# 产出可执行 jar：oj-judge-api/target/oj-judge-api-0.1.0-SNAPSHOT.jar
```

运行级（自测环境：MySQL `localhost:3308`，Redis `localhost:6379`，API `SERVER_PORT=18080`，因本机 8080 已被其他进程占用）：

- Flyway：`Migrating schema oj_judge to version "1 - baseline"`，`flyway_schema_history` 成功写入 version=1；库中仅有该历史表
- `GET /actuator/health` → HTTP 200，`"status":"UP"`，含 `components.db`、`components.redis`，且均为 UP
- `GET /api/ping` → `{"code":0,"message":"ok","data":{"service":"oj-judge-api","profile":"api","time":"..."}}`，响应头带 `X-Trace-Id`
- 请求头传入 `X-Trace-Id` 时原样回写
- `GET /v3/api-docs` → HTTP 200，paths 含 `/api/ping`
- `GET /swagger-ui.html` → 302 至 `/swagger-ui/index.html`，页面可见 `GET /api/ping`
- 启动日志出现 `JWT_SECRET` / `INTERNAL_TOKEN` 默认占位 WARN
- 请求日志 pattern 含 `%X{traceId}`

默认端口 8080、Compose 内主机名 `mysql` / `redis` 的联调仍待 A6 / A7 按 README 与 E2 / E4 验收。

## 遗留问题

- 本机默认 `localhost:3306` 的 MySQL 不是本项目账号，A7 本地启动需自备 `oj_judge` 库与 `MYSQL_*`。
- Boot 默认 generated security password 仍会打印，不影响 P0 放行。
- P0 无业务 Mapper，启动有空包警告。
- `@WebMvcTest` 不会自动套上 common 的 `FilterRegistrationBean`，Ping 切片测试未断言 `X-Trace-Id`；运行级已验证该响应头。
- Compose 镜像、健康检查、`.env.example` 由 A6 负责；README 与 E1–E6 由 A7 负责。

## 下游接口

冻结坐标不变。API 默认 profile `api`，默认端口 `8080`。

### 给 A5

- 开发代理目标：`http://localhost:8080`
- `GET /api/ping` 成功体：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "service": "oj-judge-api",
    "profile": "api",
    "time": "2026-12-29T11:06:35+08:00"
  }
}
```

- 首页展示 `data.service` 与 `data.time` 即可。P0 不配 CORS，走 Vite `/api` 代理。

### 给 A6

- 构建模块：`oj-judge-api`，可执行 jar 由 `spring-boot-maven-plugin` 打包
- 容器环境变量：`SPRING_PROFILES_ACTIVE=api`，`SERVER_PORT=8080`，`MYSQL_HOST=mysql`，`REDIS_HOST=redis`，以及 `MYSQL_PORT` / `MYSQL_USER` / `MYSQL_PASSWORD` / `REDIS_PORT` / `REDIS_PASSWORD` / `JWT_SECRET` / `INTERNAL_TOKEN` / `SANDBOX_BASE_URL`
- 本地进程：`MYSQL_HOST=localhost`，`REDIS_HOST=localhost`
- 健康检查：`GET http://localhost:8080/actuator/health`，期望 `"status":"UP"` 且能看到 `components.db`、`components.redis`
- API 需等 MySQL、Redis 健康后再启动，否则 Flyway / 数据源会导致启动失败
- 库名 `oj_judge`；首次启动执行 `V1__baseline.sql`，只建 `flyway_schema_history`

### 给 A7

- OpenAPI：`http://localhost:8080/v3/api-docs`
- Swagger UI：`http://localhost:8080/swagger-ui.html`（302 到 `/swagger-ui/index.html`），应能看到 ping
- E2：未授权访问 health 也能看到 db / redis 细节
- 使用默认 `JWT_SECRET=CHANGE_ME_IN_ENV` 启动时日志有 WARN
- 验收清单 12.2 中 API 三项（health、ping、Swagger）已在本任务运行级自测通过；Compose 全链路仍由 A7 勾选
