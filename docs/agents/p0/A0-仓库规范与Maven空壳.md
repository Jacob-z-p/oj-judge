# A0 仓库规范与 Maven 空壳

## 目标

完成 P0 的仓库初始化、根规范文件、目录占位和 Maven 多模块空壳，使后续 A1–A7 能在冻结坐标上继续实现。

明确不做：

- `Result` / `ErrorCode`、`PingController`、统一异常、TraceId
- 前端工程、完整 `docker-compose.yml`、Dockerfile、README 六段
- Flyway 业务表、登录、题目、判题、沙箱执行
- P1 及以后能力

## 改动文件

新增：

- `.gitignore`
- `.editorconfig`
- `docs/api.md`
- `deploy/mysql/init/01-charset.sql`
- `deploy/nginx/README.md`
- `deploy/sandbox/README.md`
- `oj-judge-server/pom.xml`
- `oj-judge-server/oj-judge-common/pom.xml`
- `oj-judge-server/oj-judge-api/pom.xml`
- `oj-judge-server/oj-judge-worker/pom.xml`
- `oj-judge-server/oj-judge-sandbox/pom.xml`
- 各子模块 `src/main/java`、`src/main/resources`、`src/test/java` 包目录及 `.gitkeep`
- 本文 `docs/agents/p0/A0-仓库规范与Maven空壳.md`

仓库操作：

- 本地 `git init -b main`
- 远程 `github` 与 `origin` 均指向 `https://github.com/Jacob-z-p/oj-judge.git`

未改设计文档：对照后未发现必须回写的路径或口径错误。

## 开发过程

1. 阅读 `AGENTS.md`、基线文档、P0 详细文档和既有过程文档，确认 A0 边界。
2. 确认工作区尚未 `git init`，远程 `Jacob-z-p/oj-judge` 为空仓库。
3. 初始化本地仓库，默认分支 `main`。未修改 `git config`。本机已有 `user.name=jacob-z-p`。
4. 写入 `.gitignore`、`.editorconfig`。`.gitignore` 包含 `AGENTS.md`、`.env`、`target/`、`node_modules/`、`dist/`、IDE、日志和 `application-local.yml`。
5. 按 P0 目录树创建 `deploy/mysql`、`deploy/nginx`、`deploy/sandbox` 与 `docs/api.md` 占位。
6. 创建父 POM 与四子模块空壳：`groupId=com.ojjudge`，版本 `0.1.0-SNAPSHOT`，Java 21，Spring Boot 4.2.1。父 POM `dependencyManagement` 锁定 MyBatis-Plus BOM 3.5.19 与 springdoc 3.3.1。
7. `api` / `worker` / `sandbox` 仅依赖 `common`，三者互不依赖。子模块暂不引入 Spring Boot starter，避免 A0 空壳被启动插件绑定。
8. 执行 `mvn validate`、`mvn package`、`spotless:check`。

## 与 P0 文档的差异

- 子模块 POM 目前只声明模块间依赖，未写入 P0 第 5–7 节的 starter 列表。这些依赖留给 A1–A4 在实现对应服务时加入；版本已在父 POM 锁定。
- 未创建 `application.yml`、启动类、Flyway SQL。目录已预留，内容由 A2–A4 填写。
- 未创建根 `README.md`、`.env.example`、`docker-compose.yml`、`oj-judge-web/`，分别留给 A7、A6、A5。
- 父 POM 增加 Spotless 3.12.0（Google Java Format），与 P0 第 10.2 节一致；不纳入 P0 验收。
- `deploy/mysql/init/01-charset.sql` 按 P0 第 9.4 节作为可选字符集脚本落地，供 A6 挂载。

## 自测命令与结果

环境：Windows 11，JDK 21.0.10，Maven 3.9.11。

```text
mvn -f oj-judge-server/pom.xml -q validate
# 退出码 0

mvn -f oj-judge-server/pom.xml -q -DskipTests package
# 退出码 0
# 产出：
#   oj-judge-common/target/oj-judge-common-0.1.0-SNAPSHOT.jar
#   oj-judge-api/target/oj-judge-api-0.1.0-SNAPSHOT.jar
#   oj-judge-worker/target/oj-judge-worker-0.1.0-SNAPSHOT.jar
#   oj-judge-sandbox/target/oj-judge-sandbox-0.1.0-SNAPSHOT.jar

mvn -f oj-judge-server/pom.xml validate
# Reactor：common → api → worker → sandbox，BUILD SUCCESS

mvn -f oj-judge-server/pom.xml -q spotless:check
# 退出码 0

git check-ignore -v AGENTS.md
# .gitignore:2:AGENTS.md

git check-ignore -v .env
# .gitignore:5:.env
```

## 遗留问题

- 空壳 jar 尚不可运行。A2–A4 需补启动类、配置、依赖，并启用 `spring-boot-maven-plugin`。
- A0 未把 `spring-boot-starter-*` 写入子模块，避免空模块被误当成可启动服务。下游加依赖时不要改已冻结的 groupId、版本和模块依赖方向。
- `oj-judge-web/`、Compose、README 仍缺失，属于 A5–A7。
- Spotless 使用插件默认的 `google-java-format` 2.x；若后续要固定格式器版本，由实现 Java 代码的任务在父 POM 中补钉。

## 下游接口

冻结约定：

| 项 | 值 |
| --- | --- |
| groupId | `com.ojjudge` |
| 版本 | `0.1.0-SNAPSHOT` |
| Java | 21（`maven.compiler.release=21`） |
| Spring Boot | 4.2.1（`spring-boot-starter-parent`） |
| MyBatis-Plus | BOM `3.5.19`，starter 用 `mybatis-plus-spring-boot4-starter` |
| springdoc | `springdoc-openapi-starter-webmvc-ui` `3.3.1` |
| 模块 | `oj-judge-common`、`oj-judge-api`、`oj-judge-worker`、`oj-judge-sandbox` |
| 依赖方向 | api / worker / sandbox → common；三者互不依赖 |
| 构建入口 | `mvn -f oj-judge-server/pom.xml ...` |
| 包根 | `com.ojjudge.common` / `api` / `worker` / `sandbox` |

给各任务：

- **A1**：在 `oj-judge-common` 实现 `Result`、完整错误码、`BizException`、`TraceIdFilter`、`GlobalExceptionHandler`。common 允许依赖 `spring-web`。包目录 `api` / `error` / `web` / `util` 已建。
- **A2**：在 `oj-judge-api` 补 P0 第 5.1 节依赖、启动类 `com.ojjudge.api.OjJudgeApiApplication`、`application.yml`、`application-api.yml`、Flyway `V1__baseline.sql`、Ping、Security 放行。资源目录 `src/main/resources/db/migration/` 已建。
- **A3**：Worker 瘦 Web + Actuator，端口 8081，默认 profile `worker`，不消费队列。
- **A4**：Sandbox `GET /health`，端口 8090，默认 profile `sandbox`。
- **A5**：新建 `oj-judge-web/`，默认走 Vite `/api` 代理。
- **A6**：编写 Compose、`.env.example`、后端 Dockerfile；可挂载 `deploy/mysql/init/`。不要提交 `.env`。
- **A7**：编写根 README 六段并做 E1–E6 验收。

仓库约定：

- `AGENTS.md` 已被 `.gitignore` 忽略，提交和推送时不得强制加入。
- 远程：`github` / `origin` → `https://github.com/Jacob-z-p/oj-judge.git`。
- 过程文档继续写在 `docs/agents/p0/`。
