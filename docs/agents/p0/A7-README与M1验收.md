# A7 README 与 M1 验收

## 目标

编写根 README 与 P0 所需的 `docs/api.md`，按基线 M1 与 P0 文档 E1–E6、§12 清单做验收勾选。

明确不做：P1 及以后的登录、题目、判题、业务表、Nginx、CI。

## 改动文件

- `README.md`
- `docs/api.md`
- `oj-judge-web/README.md`
- `docs/p0-工程骨架详细开发文档.md`
- `docs/oj-judge开发文档.md`
- 本文

README 已覆盖：前置依赖、Compose 启动、本地开发启动、`MYSQL_HOST=mysql` 与 `localhost` 的区别、前端 `pnpm dev` 且不进 Compose、P0 不含 Nginx、健康检查表、端口占用等常见问题。

## 与设计文档差异

- E1 的 30 分钟冷启动：本次环境已缓存镜像，未从零拉取全部镜像重新计时。README 步骤已按实际启动路径核对，新环境仍取决于镜像拉取速度。
- 本机 3306 / 8080 冲突按 INT 文档的替代方案处理，默认文档端口未改。

## 自测结果

环境：Windows 11，JDK 21.0.10，Maven 3.9.11，Docker 29.4.0，Compose v5.1.1。前端使用 fnm Node 26.15.1、pnpm 12.31.0。系统默认 Node 仍为 20.20.2。

### E1–E6

| 编号 | 出口项 | 结果 | 证据 |
| --- | --- | --- | --- |
| E1 | 按 README 冷启动 ≤ 30 分钟 | 有条件通过 | README 已给出完整步骤。本次镜像已缓存，Compose 构建与五服务 healthy 在数分钟内完成；未做无缓存冷启动计时 |
| E2 | API health UP 且可见 db / redis | 通过 | `GET http://localhost:8080/actuator/health` → `"status":"UP"`，`components.db.status=UP`，`components.redis.status=UP` |
| E3 | Sandbox `/health` | 通过 | HTTP 200，`{"status":"UP","service":"oj-judge-sandbox","docker":"NOT_CHECKED"}` |
| E4 | Swagger 可见 ping | 通过 | `/swagger-ui.html` 302 到 `/swagger-ui/index.html`，页面可见 `GET /api/ping` |
| E5 | 前端 5173 首页 ping 成功 | 通过 | 首页展示「Ping 成功」、`service: oj-judge-api` 与 time；点击「重新探测」后仍成功 |
| E6 | 仓库无真实密钥 | 通过 | 仅有 `.env.example`；`.env` 与 `AGENTS.md` 被 ignore；未发现真实密钥 |

### §12 清单

#### 12.1 构建与启动

- [x] `mvn -f oj-judge-server/pom.xml clean package -DskipTests` 成功
- [x] `pnpm -C oj-judge-web install && pnpm -C oj-judge-web build` 成功
- [x] `docker compose up -d --build` 后 MySQL、Redis、API、Worker、Sandbox 均为 running / healthy；前端用 `pnpm dev`
- [x] README 已覆盖启动步骤。本机因端口冲突需额外设置 `MYSQL_PUBLISH_PORT`，并保证 8080 空闲

补充：`mvn -f oj-judge-server/pom.xml test package` 成功。common 4、api 2、sandbox 1 个测试通过。

#### 12.2 后端端点

- [x] `GET /actuator/health` → UP，`components.db` 与 `components.redis` 为 UP
- [x] `GET /api/ping` → `code=0`，`data.service=oj-judge-api`
- [x] `GET /swagger-ui.html` 可打开，`ping` 接口可见
- [x] Worker `8081/actuator/health` → UP
- [x] Sandbox `GET http://localhost:8090/health` → HTTP 200，字段符合契约

#### 12.3 前端

- [x] 访问 `http://localhost:5173` 首页显示 ping 成功

#### 12.4 安全与配置

- [x] 仓库无 `.env`、无真实 `JWT_SECRET` 提交
- [x] 启动检查已实现。Compose 注入 `.env` 的 `dev_jwt_secret_change_me` 时不触发该 WARN；代码缺省值 `CHANGE_ME_IN_ENV` 会 WARN。Sandbox 在占位 token 时会 WARN

#### 12.5 与里程碑 M1 对齐

- [x] Compose 启动完整空系统
- [x] 接口文档可打开（OpenAPI / Swagger UI）
- [x] 前端首页可访问（开发模式）

### 补充验收

- Worker 日志出现 `Worker skeleton started, judge consumer not enabled`
- Sandbox 日志出现 `Sandbox skeleton started, docker execution not enabled`
- Flyway 在空库执行 `V1__baseline.sql`，版本到 v1
- 五服务 healthy 时：MySQL 宿主机 3307，Redis 6379，API 8080，Worker 8081，Sandbox 8090

## 遗留问题

- E1 未在无镜像缓存的干净机器上重新计时。
- 本机继续开发时，3306 仍被 MySQL80 占用，8080 仍被 `tms-nacos` 占用。详见 INT 文档与 README 常见问题。
- 前端默认 Node 20 不满足 `engines.node >= 22`，需先切换 Node。
- P0 未做登录、题目、判题，符合阶段边界。

## 下游接口

- 新同学按根 README 启动。
- P1 从 Flyway `V2__user.sql` 与认证接口开始，不推翻 P0 的响应信封、端口、模块名与 profile 约定。
- 过程文档：`docs/agents/p0/INT-集成收口.md`、本文。
