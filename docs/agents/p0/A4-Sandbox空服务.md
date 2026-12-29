# A4 Sandbox 空服务

## 目标

实现 P0 阶段可独立启动的 `oj-judge-sandbox` 空服务：

- 启动类、默认 profile `sandbox`、端口 8090
- `GET /health` 返回 `status=UP`、`service=oj-judge-sandbox`、`docker=NOT_CHECKED`
- 预留 `INTERNAL_TOKEN` 配置
- 引入 `spring-boot-starter-webmvc` 与 Actuator

明确不做：

- `POST /internal/execute`
- Docker Socket、真实 Docker 执行、运行时镜像
- 修改 parent POM、API、Worker、前端、Compose、README
- git commit / push

## 改动文件

新增：

- `oj-judge-server/oj-judge-sandbox/src/main/java/com/ojjudge/sandbox/OjJudgeSandboxApplication.java`
- `oj-judge-server/oj-judge-sandbox/src/main/java/com/ojjudge/sandbox/api/SandboxHealthResponse.java`
- `oj-judge-server/oj-judge-sandbox/src/main/java/com/ojjudge/sandbox/controller/HealthController.java`
- `oj-judge-server/oj-judge-sandbox/src/main/java/com/ojjudge/sandbox/config/SandboxInternalProperties.java`
- `oj-judge-server/oj-judge-sandbox/src/main/java/com/ojjudge/sandbox/config/SandboxStartupLogger.java`
- `oj-judge-server/oj-judge-sandbox/src/main/resources/application.yml`
- `oj-judge-server/oj-judge-sandbox/src/main/resources/application-sandbox.yml`
- `oj-judge-server/oj-judge-sandbox/src/main/resources/logback-spring.xml`
- `oj-judge-server/oj-judge-sandbox/src/test/java/com/ojjudge/sandbox/controller/HealthControllerTest.java`
- 本文 `docs/agents/p0/A4-Sandbox空服务.md`

修改：

- `oj-judge-server/oj-judge-sandbox/pom.xml`：webmvc、actuator、测试依赖、`spring-boot-maven-plugin`
- `docs/p0-工程骨架详细开发文档.md`：Sandbox 健康契约、`internal.token`、E3 / 12.2 验收字段
- `docs/oj-judge开发文档.md`：基线 §7.4.5 补充 P0 `/health` 根 JSON

删除空壳占位：

- `oj-judge-sandbox` 下 `src/main/java`、`src/main/resources`、`src/test/java` 中的 `.gitkeep`

未改 parent POM。

## 开发过程

1. 阅读基线、P0 详细文档、A0 / A1 冻结约定。确认 Sandbox 健康路径是 `/health`，不是 `/actuator/health`。
2. 在 sandbox 模块加入 `spring-boot-starter-webmvc`、`spring-boot-starter-actuator`，依赖 common 以复用 TraceId 与全局异常处理。
3. 实现启动类与 `GET /health`。健康响应使用简单 DTO，不包 `Result`，便于 Compose `curl -fsS` 与宿主机验收直接读根字段。
4. 端口使用 `${SANDBOX_PORT:8090}`，避免共用 `.env` 中的 `SERVER_PORT=8080`。
5. `application-sandbox.yml` 读取 `INTERNAL_TOKEN` 到 `internal.token`。默认占位值启动时 WARN，P0 不校验请求头。
6. 编写 MockMvc 测试，本地 `java -jar` 启动后请求 `/health`。
7. 回写 Sandbox 相关文档中原先只写“返回 UP”、未写完整 JSON 字段的验收口径。

## 与设计文档差异

- 健康端点按 P0 建议使用简单 DTO，不走统一 `Result`。已回写基线与 P0 文档。
- 额外暴露 Actuator `/actuator/health` 与 `/actuator/info`，P0 验收仍以 `/health` 为准。
- 启动时对默认 `INTERNAL_TOKEN` 打 WARN，对齐 API 侧开发检查口径；P0 仍不实现凭证校验。
- 未引入 `spring-boot-starter-validation`。启动日志会出现 Bean Validation provider 缺失提示，不影响 `/health`。

## 自测结果

环境：Windows 11，JDK 21.0.10，Maven 3.9.11。

```text
mvn -f oj-judge-server/pom.xml -pl oj-judge-sandbox -am spotless:apply test package
# BUILD SUCCESS
# sandbox Tests run: 1, Failures: 0

java -jar oj-judge-server/oj-judge-sandbox/target/oj-judge-sandbox-0.1.0-SNAPSHOT.jar
# profile sandbox，Tomcat 8090
# 日志：Sandbox skeleton started, docker execution not enabled
# WARN：INTERNAL_TOKEN 仍为默认占位值

curl -i http://localhost:8090/health
# HTTP/1.1 200
# X-Trace-Id: <32 hex>
# {"status":"UP","service":"oj-judge-sandbox","docker":"NOT_CHECKED"}

curl http://localhost:8090/actuator/health
# {"status":"UP", ...}

curl -X POST http://localhost:8090/internal/execute
# 当前返回 HTTP 500 / code=50000
# 原因：接口未实现，且 common GlobalExceptionHandler 将 NoResourceFoundException 兜底为 500
```

自测后已停止本地 Sandbox 进程。未跑 Compose 全链路，该项留给 A6 / A7。

## 遗留问题

- P0 未实现 `/internal/execute`，也未校验 `X-Internal-Token`。
- 未挂载 Docker Socket，`docker` 固定为 `NOT_CHECKED`。
- 访问未实现路径时，common 的兜底异常处理会返回 500 而非 404。A4 不改 common；后续可由 A1 将 `NoResourceFoundException` 映射为 40400。
- 启动日志有 Validation provider 缺失提示。Sandbox P0 无校验接口，不影响健康检查。
- Compose 镜像构建与容器健康检查由 A6 / A7 验收。

## 下游接口

给 A6 / A7 的健康契约：

| 项 | 值 |
| --- | --- |
| 进程 | `oj-judge-sandbox` |
| 默认 profile | `sandbox` |
| 端口 | `${SANDBOX_PORT:8090}`，容器内与宿主机验收均为 8090 |
| 探活 URL | 宿主机 `http://localhost:8090/health`；Compose 网络 `http://sandbox:8090/health` |
| 方法 / 鉴权 | GET，P0 无鉴权 |
| 成功判定 | HTTP 200 |
| 响应体 | 根 JSON，不是 `Result` |

```json
{
  "status": "UP",
  "service": "oj-judge-sandbox",
  "docker": "NOT_CHECKED"
}
```

Compose 健康检查可继续使用：

```yaml
test: ["CMD-SHELL", "curl -fsS http://localhost:8090/health || exit 1"]
```

配置约定：

| 变量 / 键 | 说明 |
| --- | --- |
| `SPRING_PROFILES_ACTIVE=sandbox` | Compose 需单独设置，不要落到 `api` |
| `SANDBOX_PORT` | 默认 8090；不要让 Sandbox 读取 `SERVER_PORT` |
| `INTERNAL_TOKEN` → `internal.token` | P0 只绑定；示例值 `dev_internal_token_change_me` 不会触发默认占位 WARN |
| 可执行 jar | `oj-judge-sandbox/target/oj-judge-sandbox-0.1.0-SNAPSHOT.jar` |

P2 衔接：实现 `/internal/execute` 前启用 token 校验，并把 `docker` 改为真实 Engine 探测。
