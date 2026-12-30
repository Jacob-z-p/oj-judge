# oj-judge

从 0 实现的在线判题系统。需求、架构、接口与验收以 [docs/oj-judge开发文档.md](docs/oj-judge开发文档.md) 为第一期基线；P0 工程骨架细节见 [docs/p0-工程骨架详细开发文档.md](docs/p0-工程骨架详细开发文档.md)；P1 账号与题目细节见 [docs/p1-账号与题目详细开发文档.md](docs/p1-账号与题目详细开发文档.md)；P2 沙箱与判题设计见 [docs/p2-沙箱与判题详细开发文档.md](docs/p2-沙箱与判题详细开发文档.md)。

当前仓库处于 **P1 账号与题目**：可注册登录，管理员可发布题目，访客和用户可浏览已发布题目。做题页可看题、编辑代码并保存本地草稿。提交判题、沙箱执行、榜单、Nginx 与 CI 不在当前阶段。

P1 出口 / 里程碑 M2：**管理员可发布题目，用户可看题**。

## 前置条件

| 依赖 | 版本 |
| --- | --- |
| JDK | 21 |
| Maven | 3.9+ |
| Node.js | 推荐 26 LTS，最低 22 |
| pnpm | 当前稳定版；前端 `packageManager` 锁定 `pnpm@12.31.0` |
| Docker Compose | V2 |

本机默认 Node 若仍是 20，请先切换到 22+ / 26 再执行前端命令。Windows 可使用 `fnm use 26`，不必改全局 default。本机 PATH 若没有 `pnpm`，可用 `npx pnpm@12.31.0`。

## 快速启动（Compose）

用 Compose 拉起 MySQL、Redis、API、Worker、Sandbox。前端不进入 Compose，使用 `pnpm dev`。P1 不启动 Nginx。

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

- 前端题目列表：http://localhost:5173/problems
- 登录页：http://localhost:5173/login
- API 健康：http://localhost:8080/actuator/health
- Swagger UI：http://localhost:8080/swagger-ui.html

`.env` 只留在本机，不要提交。默认密钥仅用于开发。

### 开发管理员与密钥

| 项 | 开发缺省 | 要求 |
| --- | --- | --- |
| 管理员用户名 | `admin` | 由 `ADMIN_USERNAME` 指定。启动时若不存在则创建；已存在则不覆盖密码 |
| 管理员口令 | `admin_change_me` | **仅用于开发，登录后必须修改**。通过个人中心或 `POST /api/users/me/password` 修改 |
| `JWT_SECRET` | `dev_jwt_secret_change_me_32bytes` | UTF-8 长度 **至少 32 字节**。短于 32 字节时 API 拒绝启动 |

生产或演示环境必须更换 `JWT_SECRET`、`ADMIN_PASSWORD`、数据库口令等默认值。

### `MYSQL_HOST=mysql` 与 `localhost`

| 运行方式 | `MYSQL_HOST` / `REDIS_HOST` | 说明 |
| --- | --- | --- |
| 本机进程（IDE、`java -jar`、`mvn spring-boot:run`） | `localhost` | `.env.example` 按本机进程填写 |
| Compose 中的 API / Worker 容器 | `mysql` / `redis` | Compose 覆盖容器内主机名，不要改回 `localhost` |

容器内访问宿主机映射端口会失败。本机进程也不要使用 Docker 服务名 `mysql` / `redis`。

`MYSQL_PASSWORD` 的开发缺省值是 `oj_password_change_me`，与 `.env.example`、API / Worker 本地默认配置一致。

## 本地开发启动顺序

适合改后端代码、用 IDE 启动进程。P1 不构建沙箱运行时镜像。

1. 启动 MySQL 与 Redis。可用 `docker compose up -d mysql redis`。
2. 启动 Sandbox，确认 http://localhost:8090/health 。
3. 启动 API，确认 http://localhost:8080/actuator/health 。Flyway 应执行到 V4。
4. 启动 Worker，确认 http://localhost:8081/actuator/health 。
5. 在 `oj-judge-web` 执行 `pnpm dev`。

后端可先打包再运行：

```bash
mvn -f oj-judge-server/pom.xml test package
java -jar oj-judge-server/oj-judge-sandbox/target/oj-judge-sandbox-0.1.0-SNAPSHOT.jar
java -jar oj-judge-server/oj-judge-api/target/oj-judge-api-0.1.0-SNAPSHOT.jar
java -jar oj-judge-server/oj-judge-worker/target/oj-judge-worker-0.1.0-SNAPSHOT.jar
```

本机进程请导出与 `.env` 一致的 `MYSQL_*` / `REDIS_*` / `JWT_SECRET` / `ADMIN_*`。若 Compose MySQL 映射到了非 3306 端口，本机进程要把 `MYSQL_PORT` 改成该宿主机端口；Compose 内容器仍使用 `MYSQL_PORT=3306`。

Worker 默认 profile 为 `worker`、端口 8081；Sandbox 默认 profile 为 `sandbox`、端口 8090。不要让这两个进程落到 `api` 或 `8080`。

## P1 使用说明

1. 打开 http://localhost:5173 ，进入题目列表。
2. 注册普通用户并登录；或使用开发管理员 `admin` / `admin_change_me` 登录后立即改密。
3. 管理员从顶栏「管理」进入题目管理，创建题目、保存至少 1 组用例后发布。
4. 访客和普通用户可在列表中打开已发布题目，查看 Markdown 题面与样例，切换语言并保留本地草稿。
5. 做题页提交按钮：未登录跳转登录页；已登录提示「提交与判题将在 P2 提供」，不会调用提交接口。

鉴权请求头：`Authorization: Bearer <accessToken>`。

公开接口：`GET /api/problems`、`GET /api/problems/{id}`。公开详情不含参考说明和隐藏用例。

管理端接口前缀：`/api/admin/problems`。普通用户访问返回 403。

雪花 ID 超出 JavaScript 安全整数。接口 JSON 中的用户 / 题目 ID 以字符串返回，前端按字符串处理。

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

P1 接口说明见 [docs/api.md](docs/api.md)。运行中的契约以 OpenAPI 为准。`GET /actuator/health`、Swagger UI、`GET /api/ping` 无需登录。

## 常见问题

### 端口占用

默认端口：MySQL 3306、Redis 6379、API 8080、Worker 8081、Sandbox 8090、前端 5173。

先查占用进程或容器，再决定是否改映射。不要卸载或改掉本机已安装的 MySQL 服务，也不要删除其他业务容器。

若 3306 已被本机 MySQL 占用，Compose 无法再绑定该端口。可在 `.env` 中设置例如 `MYSQL_PUBLISH_PORT=3307`，然后重新 `docker compose up -d`。这只改变宿主机映射；容器内 API / Worker 仍连接 `mysql:3306`。本机进程若要连这套 Compose MySQL，需把 `MYSQL_PORT` 设为 `3307`。

若 8080 被其他服务占用，`GET http://localhost:8080/actuator/health`、Swagger 与前端 Vite 代理都会失败。验收默认仍使用 8080。仅在无法释放时，才临时设置 `API_PUBLISH_PORT`，并同步修改 `oj-judge-web/vite.config.ts` 的代理目标。

同类变量还有 `REDIS_PUBLISH_PORT`、`WORKER_PUBLISH_PORT`、`SANDBOX_PUBLISH_PORT`。

### MySQL 未 ready

`docker compose ps` 中 mysql 应为 `healthy`。首次拉起需要初始化数据目录，可能超过几十秒。API / Worker 会等待 MySQL、Redis 健康后再启动。

若日志出现 `Access denied`，核对本机进程使用的 `MYSQL_USER` / `MYSQL_PASSWORD` 是否与创建数据卷时的 `.env` 一致。改密码后如仍失败，需要确认是否还在使用旧数据卷。

### Flyway 失败

P1 在 `V1__baseline.sql` 之后追加 `V2__user.sql`、`V3__problem.sql`、`V4__column_comments.sql`。确认库名是 `oj_judge`，账号能连上目标 MySQL，且没有连到另一套无关实例。不要修改已经执行过的迁移脚本。

### JWT 启动失败

若日志提示 `JWT_SECRET UTF-8 长度必须不少于 32 字节`，把 `.env` 中的 `JWT_SECRET` 换成不少于 32 字节的值后重建 API。P0 示例 `dev_jwt_secret_change_me` 只有 24 字节，不能继续使用。

### Redis 连接拒绝

确认 Redis 容器 healthy，本机进程使用 `REDIS_HOST=localhost`。若设置了 `REDIS_PASSWORD`，应用与健康检查都要带上同一密码。

### 前端请求失败

确认 API 已在 8080 监听，且前端通过 `pnpm dev` 访问 5173。默认走 Vite `/api` 代理，不要把浏览器直接跨域打到其他端口，除非你同时改了代理配置。
