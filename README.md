# oj-judge

从 0 实现的在线判题系统。需求、架构、接口与验收以 [docs/oj-judge开发文档.md](docs/oj-judge开发文档.md) 为第一期基线；P0 工程骨架细节见 [docs/p0-工程骨架详细开发文档.md](docs/p0-工程骨架详细开发文档.md)；P1 账号与题目细节见 [docs/p1-账号与题目详细开发文档.md](docs/p1-账号与题目详细开发文档.md)。

当前仓库处于 **P0 工程骨架**：可编译、可启动空服务，提供健康检查、`GET /api/ping`、OpenAPI 与前端首页探测。P1 详细开发文档已就绪，登录、题目与业务表尚未实现。判题、Nginx 与 CI 不在当前阶段。

## 前置条件

| 依赖 | 版本 |
| --- | --- |
| JDK | 21 |
| Maven | 3.9+ |
| Node.js | 推荐 26 LTS，最低 22 |
| pnpm | 当前稳定版；前端 `packageManager` 锁定 `pnpm@12.31.0` |
| Docker Compose | V2 |

本机默认 Node 若仍是 20，请先切换到 22+ / 26 再执行前端命令。Windows 可使用 `fnm use 26`，不必改全局 default。

## 快速启动（Compose）

P0 用 Compose 拉起 MySQL、Redis、API、Worker、Sandbox。前端不进入 Compose，使用 `pnpm dev`。P0 不启动 Nginx。

```bash
cp .env.example .env
docker compose up -d --build
```

Windows PowerShell：

```powershell
Copy-Item .env.example .env
docker compose up -d --build
```

另开终端启动前端：

```bash
cd oj-judge-web
pnpm install
pnpm dev
```

启动后访问：

- 前端首页：http://localhost:5173
- API 健康：http://localhost:8080/actuator/health
- Swagger UI：http://localhost:8080/swagger-ui.html

`.env` 只留在本机，不要提交。默认密钥仅用于开发。

### `MYSQL_HOST=mysql` 与 `localhost`

| 运行方式 | `MYSQL_HOST` / `REDIS_HOST` | 说明 |
| --- | --- | --- |
| 本机进程（IDE、`java -jar`、`mvn spring-boot:run`） | `localhost` | `.env.example` 按本机进程填写 |
| Compose 中的 API / Worker 容器 | `mysql` / `redis` | Compose 覆盖容器内主机名，不要改回 `localhost` |

容器内访问宿主机映射端口会失败。本机进程也不要使用 Docker 服务名 `mysql` / `redis`。

`MYSQL_PASSWORD` 的开发缺省值是 `oj_password_change_me`，与 `.env.example`、API / Worker 本地默认配置一致。

## 本地开发启动顺序

适合改后端代码、用 IDE 启动进程。P0 不导入演示数据，也不构建沙箱运行时镜像。

1. 启动 MySQL 与 Redis。可用 `docker compose up -d mysql redis`。
2. 启动 Sandbox，确认 http://localhost:8090/health 。
3. 启动 API，确认 http://localhost:8080/actuator/health 。
4. 启动 Worker，确认 http://localhost:8081/actuator/health 。
5. 在 `oj-judge-web` 执行 `pnpm dev`。

后端可先打包再运行：

```bash
mvn -f oj-judge-server/pom.xml test package
java -jar oj-judge-server/oj-judge-sandbox/target/oj-judge-sandbox-0.1.0-SNAPSHOT.jar
java -jar oj-judge-server/oj-judge-api/target/oj-judge-api-0.1.0-SNAPSHOT.jar
java -jar oj-judge-server/oj-judge-worker/target/oj-judge-worker-0.1.0-SNAPSHOT.jar
```

本机进程请导出与 `.env` 一致的 `MYSQL_*` / `REDIS_*`。若 Compose MySQL 映射到了非 3306 端口，本机进程要把 `MYSQL_PORT` 改成该宿主机端口；Compose 内容器仍使用 `MYSQL_PORT=3306`。

Worker 默认 profile 为 `worker`、端口 8081；Sandbox 默认 profile 为 `sandbox`、端口 8090。不要让这两个进程落到 `api` 或 `8080`。

## 健康检查与 OpenAPI

| 用途 | 默认 URL |
| --- | --- |
| API 聚合健康 | http://localhost:8080/actuator/health |
| Ping | http://localhost:8080/api/ping |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Worker 健康 | http://localhost:8081/actuator/health |
| Sandbox 健康 | http://localhost:8090/health |
| 前端开发服 | http://localhost:5173 |

P0 接口说明见 [docs/api.md](docs/api.md)。运行中的契约以 OpenAPI 为准。

## 常见问题

### 端口占用

P0 默认端口：MySQL 3306、Redis 6379、API 8080、Worker 8081、Sandbox 8090、前端 5173。

先查占用进程或容器，再决定是否改映射。不要卸载或改掉本机已安装的 MySQL 服务，也不要删除其他业务容器。

若 3306 已被本机 MySQL 占用，Compose 无法再绑定该端口。可在 `.env` 中设置例如 `MYSQL_PUBLISH_PORT=3307`，然后重新 `docker compose up -d`。这只改变宿主机映射；容器内 API / Worker 仍连接 `mysql:3306`。本机进程若要连这套 Compose MySQL，需把 `MYSQL_PORT` 设为 `3307`。

若 8080 被其他服务占用，`GET http://localhost:8080/actuator/health`、Swagger 与前端 Vite 代理都会失败。P0 验收默认仍使用 8080。仅在无法释放时，才临时设置 `API_PUBLISH_PORT`，并同步修改 `oj-judge-web/vite.config.ts` 的代理目标。

同类变量还有 `REDIS_PUBLISH_PORT`、`WORKER_PUBLISH_PORT`、`SANDBOX_PUBLISH_PORT`。

### MySQL 未 ready

`docker compose ps` 中 mysql 应为 `healthy`。首次拉起需要初始化数据目录，可能超过几十秒。API / Worker 会等待 MySQL、Redis 健康后再启动。

若日志出现 `Access denied`，核对本机进程使用的 `MYSQL_USER` / `MYSQL_PASSWORD` 是否与创建数据卷时的 `.env` 一致。改密码后如仍失败，需要确认是否还在使用旧数据卷。

### Flyway 失败

P0 只有 `V1__baseline.sql`，不建业务表。确认库名是 `oj_judge`，账号能连上目标 MySQL，且没有连到另一套无关实例。

### Redis 连接拒绝

确认 Redis 容器 healthy，本机进程使用 `REDIS_HOST=localhost`。若设置了 `REDIS_PASSWORD`，应用与健康检查都要带上同一密码。

### 前端 ping 失败

确认 API 已在 8080 监听，且前端通过 `pnpm dev` 访问 5173。P0 默认走 Vite `/api` 代理，不要把浏览器直接跨域打到其他端口，除非你同时改了代理配置。
