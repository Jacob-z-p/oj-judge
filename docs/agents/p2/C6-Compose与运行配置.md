# C6 Compose 与运行配置

## 目标

完成 P2 T13 的配置部分：按详细文档更新 `docker-compose.yml` 与 `.env.example`，重建并拉起整套 Compose 服务，验证容器化部署下判题链路可用。

明确不做：

- 编写或修改 `deploy/judge-samples/**`、根目录 `README.md`、`docs/api.md`（留给 C5 / C7）
- 全量样例回归、浏览器验收、四种语言全部结论
- 修改 API / Worker / Sandbox / 前端业务代码
- 把 `.env` 或 `AGENTS.md` 提交入库
- 执行 `docker compose down -v`，或清理他人的容器、卷和进程
- 第二期能力，以及 P3 / P4 的 Nginx、前端进 Compose、CI

## 开发任务

1. 阅读分工、C1–C4 过程文档、P2 §10 与各模块实际配置。
2. 按 §10.3、§10.4 更新 `.env.example` 和 `docker-compose.yml`：Docker Socket、8090 回环绑定、时区、内部令牌、各服务环境变量、运行时镜像 build-only profile。
3. 本机 `.env` 仅补齐缺失的非密钥配置项，不提交。
4. `docker compose config` 校验后重建并启动全部服务。
5. 确认五服务健康、沙箱 `docker=UP`、8090 只监听回环，并通过 API 提交至少一条代码得到 AC。
6. 保持整套服务运行，供 C7 验收。撰写本过程文档并提交推送。

## 开发过程

1. 核对现状：Compose 仍是 P0 / P1 形态。Sandbox 使用 `env_file: .env`，未挂 Docker Socket，8090 映射到所有网卡；旧沙箱 `/health` 仍返回 `docker=NOT_CHECKED`。Worker / API 容器也是旧镜像。MySQL、Redis 一直 healthy，库数据保留。
2. 阅读 C2 下游接口：仅 Sandbox 挂载 Socket；注入 `INTERNAL_TOKEN`、`SANDBOX_*`、`DOCKER_HOST`；工作卷由 Sandbox 创建；Sandbox 不要读数据库口令和 JWT。阅读 C3 下游接口：Worker 需要 `SANDBOX_BASE_URL` 与一致的 `INTERNAL_TOKEN`，健康检查为 `8081` 的 `/actuator/health`。
3. 发现并行中的 C5 正在跑独立沙箱：宿主机进程监听 `18095`，实例标识 `c5-samples`，工作卷 `oj-judge-sandbox-work-c5`，辅助容器 `oj-sandbox-helper-c5-samples`。沙箱残留清理按 `oj.sandbox.owner` 隔离，Compose 使用默认实例 `default` 和工作卷 `oj-judge-sandbox-work`，因此重建本项目 Compose 服务不会碰到 C5 资源。
4. 按 §10.4 改 Compose：API / Worker / Sandbox 增加 `TZ=Asia/Shanghai`；Worker 等待 API healthy 以保证 Flyway 完成；Worker 不依赖 Sandbox 健康。Sandbox 去掉 `env_file`，显式传入内部令牌和沙箱变量，挂载 `/var/run/docker.sock`，端口改为 `127.0.0.1:${SANDBOX_PUBLISH_PORT:-8090}:8090`。新增 `sandbox-runtime` build-only 服务。工作卷不写入 Compose `volumes`。
5. 按 §10.3 补齐 `.env.example` 的 `JUDGE_MAX_RETRIES`、`SANDBOX_CONCURRENCY`、`SANDBOX_RUNTIME_IMAGE`，并注明 Sandbox 不读取 `.env`、8090 回环绑定、运行时镜像需事先构建。本机 `.env` 只追加了上述三个缺失键。
6. `docker compose config -q` 通过后执行 `docker compose up -d --build`。三个应用镜像重建成功；MySQL / Redis 容器保持运行。随后完成健康检查、回环绑定和 API 提交 AC 验证。未改 Dockerfile，容器内访问 Docker Socket 一次成功。

## 改动文件

修改：

- `docker-compose.yml`
- `.env.example`
- 本文 `docs/agents/p2/C6-Compose与运行配置.md`

本机未入库：

- `.env`：仅追加 `JUDGE_MAX_RETRIES`、`SANDBOX_CONCURRENCY`、`SANDBOX_RUNTIME_IMAGE`

未改：Java 业务代码、各模块 yml、Dockerfile、前端、`deploy/judge-samples/**`、`README.md`、`docs/api.md`、设计文档、`AGENTS.md`。未停止 C5 的沙箱进程，未删除 `oj-judge-sandbox-work-c5` 与 `oj-sandbox-helper-c5-samples`。

## 结果

- 五个 Compose 服务均为 healthy。
- Sandbox `/health` 返回 `docker=UP`，Docker 客户端连接 `unix:///var/run/docker.sock`。
- 宿主机 `8090` 只监听 `127.0.0.1`。
- Sandbox 容器环境变量不含数据库口令和 JWT。
- 仅 Sandbox 挂载 Docker Socket。
- Flyway 保持 V6，未执行破坏性清库。
- API 提交 C++ A+B 后得到 `FINISHED` / `AC`。

## 与设计文档差异

- §10.4 增量未写出 `SANDBOX_INSTANCE_ID`。实现按 C2 下游接口增加该项，默认 `default`，便于同一 Docker 上区分多套环境。未改设计文档。
- §10.4 增量未重复 `SANDBOX_PORT` / `SERVER_PORT`。这两项是 P0 已有配置，按“原有配置保留”继续覆盖为 8090。
- `.env.example` 额外注明：Sandbox 不读取 `.env`、宿主机不要整体导入 `.env`、本机 MySQL 占用 3306 时应改映射端口。属于说明补充。
- 分工文档仍把 Compose 收口写在旧的 C6「样例回归与集成验收」中。本次按当前任务说明只做 T13 配置部分，过程文档使用指定文件名。
- Q15（宿主机 `java -jar` 默认只绑回环）未在本次实现。Compose 已把 8090 绑到 `127.0.0.1`，容器内进程仍需监听 `0.0.0.0` 才能被 Worker 访问。

未发现阻塞容器化部署的 Dockerfile、挂载或权限问题，因此没有改业务代码或设计文档。

## 验收情况

对应本次任务可独立验证的部分：

- `docker compose config` 通过
- 重建后五服务健康
- 沙箱 `docker=UP`
- 8090 仅回环
- 至少一条 API 提交得到 AC

四种语言全量样例、浏览器页面、README / `docs/api.md` 留给 C5 / C7。

## 遇到的问题与处理

| 编号 | 问题 | 处理 |
| --- | --- | --- |
| 1 | C5 正在宿主机 `18095` 跑独立沙箱并执行样例脚本 | 不停止该进程，不清理其容器和卷。Compose 沙箱使用不同实例标识与工作卷 |
| 2 | 旧 Compose 沙箱占用 `8090` 且未接 Docker | 重建本项目 `sandbox` 容器，不执行 `down -v` |
| 3 | 本机 `.env` 缺少 P2 新增键 | 本地追加，不提交、不在文档中记录密钥 |
| 4 | PowerShell 下 `Invoke-WebRequest` 把健康检查 JSON 显示成字节数组 | 改以 `docker compose ps` 的 healthy 状态和 Python 请求结果为准 |

## 自测结果

环境：Windows，Docker Desktop，Compose。运行时镜像 `oj-judge/runtime:1.0` 事先已存在。

```text
docker compose config -q
# 通过

docker compose --profile build-only config --services
# mysql redis api worker sandbox sandbox-runtime

docker compose up -d --build
# api / worker / sandbox 镜像重建成功并启动
# mysql / redis 保持原容器与数据卷

docker compose ps
# 五个服务均为 healthy
# sandbox 端口：127.0.0.1:8090->8090/tcp

GET http://127.0.0.1:8090/health
# {"status":"UP","service":"oj-judge-sandbox","docker":"UP"}

GET http://127.0.0.1:8080/actuator/health
GET http://127.0.0.1:8081/actuator/health
# 均为 UP

netstat
# 8090 仅 127.0.0.1 监听
```

配置核对（不输出密钥）：

- Sandbox 无 `env_file`，环境变量键为 `DOCKER_HOST`、`INTERNAL_TOKEN`、`SANDBOX_*`、`SERVER_PORT`、`SPRING_PROFILES_ACTIVE`、`TZ`
- Sandbox 不含 `MYSQL_PASSWORD`、`JWT_SECRET` 等键
- 仅 Sandbox 挂载 `/var/run/docker.sock`
- Compose `volumes` 仍只有 `mysql-data`、`redis-data`
- API 日志：schema 已是 V6，无需迁移
- Worker 日志：`sandbox=http://sandbox:8090`，时区为 `+08:00`

API 提交：

- 使用本机管理员账号登录，向已发布题 A+B（`2137876963605037058`）提交 C++ 正确代码
- 立即返回字符串 `submissionId` 与 `PENDING`
- 随后 `JUDGING`，最终 `FINISHED` / `AC`，`timeUsedMs=3`，`memoryUsedKb=3456`
- Worker 记录该提交 `verdict=AC`

并行环境：C5 沙箱进程、`oj-sandbox-helper-c5-samples`、`oj-judge-sandbox-work-c5` 在验收后仍然存在。Compose 沙箱使用 `oj-sandbox-helper-default` 与 `oj-judge-sandbox-work`。

未打印密钥。未执行 `docker compose down -v`。

## 遗留问题

- 根目录 `README.md` 仍停留在 P1 描述，启动步骤需由 C7 按本文「下游接口」更新。
- `docs/api.md`、前端 README 仍待收口。
- 默认 `INTERNAL_TOKEN`、`JWT_SECRET`、管理员口令仍是开发占位值，启动会打 WARN。
- 本次只验证了一条 C++ AC。四种语言全量样例、WA / CE / TLE 等结论和浏览器流程留给 C7。
- 宿主机直接 `java -jar` 启动 Sandbox 时，进程仍可能监听所有网卡（Q15）。Compose 部署已限制为回环映射。
- 开发期间库中原有 PENDING 提交已被新 Worker 消费，属于预期行为。

## 下游接口

给 C7 编写 README 和做集成验收。

### 启动步骤

1. 复制环境文件并按本机修改，不要提交 `.env`：

```powershell
Copy-Item .env.example .env
```

本机若 MySQL 已占用 3306，保持 `.env` 中 `MYSQL_PUBLISH_PORT=3307`。宿主机进程连库时再设 `MYSQL_PORT=3307`。

2. 构建运行时镜像（沙箱不会在运行期拉取）：

```powershell
docker compose --profile build-only build sandbox-runtime
```

或：

```powershell
docker build -t oj-judge/runtime:1.0 deploy/sandbox
```

3. 构建并启动全部服务：

```powershell
docker compose up -d --build
docker compose ps
```

4. 确认：

- `GET http://127.0.0.1:8080/actuator/health`
- `GET http://127.0.0.1:8081/actuator/health`
- `GET http://127.0.0.1:8090/health`，其中 `docker` 应为 `UP`
- 宿主机 `8090` 只绑定 `127.0.0.1`

5. 前端仍用 `pnpm dev`，不进入 Compose。不要执行 `docker compose down -v`，以免清空数据库。

### 配置约定

| 项 | 约定 |
| --- | --- |
| 内部令牌 | `INTERNAL_TOKEN` 由 `.env` 提供。Worker 经 `env_file` 读取；Sandbox 由 Compose 显式注入，二者必须一致且不能为空 |
| Worker 访问沙箱 | 容器内 `SANDBOX_BASE_URL=http://sandbox:8090` |
| Docker | 仅 Sandbox 挂载 `/var/run/docker.sock`，`DOCKER_HOST=unix:///var/run/docker.sock` |
| 工作卷 | 默认 `oj-judge-sandbox-work`，由 Sandbox 创建，不要写入 Compose `volumes` |
| 实例标识 | 默认 `SANDBOX_INSTANCE_ID=default`。同一 Docker 上并行多套环境时必须区分 |
| 时区 | API / Worker / Sandbox 容器 `TZ=Asia/Shanghai` |
| 8090 | 只绑定回环，供本机调试；容器网络内使用 `sandbox:8090` |
| Sandbox 密钥面 | 不读取 `.env`，拿不到数据库口令和 JWT |
| 启动顺序 | Worker 等待 API healthy，以便 Flyway 完成。Worker 不依赖 Sandbox 健康 |
| 运行时镜像 | `SANDBOX_RUNTIME_IMAGE` 默认 `oj-judge/runtime:1.0` |
| 健康检查 | API `8080/actuator/health`，Worker `8081/actuator/health`，Sandbox `8090/health` |

宿主机单独启动 Worker / Sandbox 前，先停止对应 Compose 容器以释放端口。不要把 `.env` 整体导入宿主机进程，其中 `SERVER_PORT=8080` 会覆盖 Worker / Sandbox 端口。

### 当前运行状态

验收结束后整套 Compose 服务保持运行，可供 C7 继续验收。C5 的独立沙箱实例未纳入本次启停范围。

## 提交说明

只提交 `docker-compose.yml`、`.env.example` 和本文，使用简体中文说明，并推送到 `origin main`。不包含 `.env`、`AGENTS.md` 和 `deploy/judge-samples/**`。
