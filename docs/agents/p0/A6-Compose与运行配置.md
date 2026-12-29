# A6 Compose 与运行配置

## 目标

完成本波次可独立落地的 Compose、镜像与环境变量：

- 编写 `docker-compose.yml`、`.env.example`
- 编写后端共用 Dockerfile，运行镜像安装 `curl`
- 拉起 MySQL 与 Redis，供本机 API / Worker 开发
- 应用模块已能打包时，尝试完整 `docker compose up -d --build`

明确不做：

- 修改 api / worker / sandbox / common 的 Java 代码
- 修改前端、编写完整 README
- 把 `.env` 写入仓库
- git commit / push
- P0 范围外的前端 Compose、Nginx、Docker Socket

## 改动文件

新增：

- `docker-compose.yml`
- `.env.example`
- `oj-judge-server/Dockerfile`
- `oj-judge-server/.dockerignore`
- 本文 `docs/agents/p0/A6-Compose与运行配置.md`

修改：

- `docs/p0-工程骨架详细开发文档.md`：共用 Dockerfile 路径、运行镜像安装 `curl`、`.env.example` 本机默认 `localhost`、MySQL 健康检查改用 root、补充 `SANDBOX_PORT`、禁止向 MySQL 容器注入 `MYSQL_HOST`、Worker / Sandbox 覆盖 `SERVER_PORT`
- `docs/oj-judge开发文档.md`：目录树补充 Dockerfile；§7.11 明确 Compose 覆盖容器内主机名
- `deploy/mysql/init/01-charset.sql`：沿用 A0 脚本，未改内容

未改：Java 业务代码、前端、README。本地 `.env` 仅本机使用，已被 `.gitignore` 忽略。

## 本波次已完成

1. Compose 拉起 MySQL 8.4、Redis 7.4、API、Worker、Sandbox。前端不进 Compose，无 Nginx。
2. 各应用服务单独设置 `SPRING_PROFILES_ACTIVE`：`api` / `worker` / `sandbox`。`.env.example` 不写死该变量。
3. 容器内 API / Worker 使用 `MYSQL_HOST=mysql`、`REDIS_HOST=redis`。`.env.example` 按本机进程填写 `localhost`。
4. 端口映射：API 8080、Worker 8081、Sandbox 8090、MySQL 3306、Redis 6379。
5. 三个后端共用 `oj-judge-server/Dockerfile`：Maven 构建 + `eclipse-temurin:21-jre`，运行阶段安装 `curl`。
6. MySQL 挂载 `deploy/mysql/init/`，库字符集脚本保持 A0 版本。
7. MySQL 容器只注入官方镜像所需账号变量，不注入整份 `.env`。
8. 发现共用 `.env` 的 `SERVER_PORT=8080` 会被 Spring Boot 绑定到 `server.port` 后，Compose 为 Worker / Sandbox 分别覆盖为 8081 / 8090。

## 待应用模块完成后的收口

完整 Compose 验收仍待宿主机端口释放后执行：

1. 释放本机 `3306`（当前被本机 MySQL Server 8.0 占用）后，重新 `docker compose up -d mysql`，确认 `oj_judge` 库、`utf8mb4` 与 health。
2. 释放本机 `8080`（当前被其他容器占用）后，启动 API，验收 `GET /actuator/health`。
3. MySQL healthy 后启动 Worker，验收 `GET /actuator/health`。
4. 执行完整 `docker compose up -d --build`，确认五服务均为 running / healthy。
5. 本机进程连接 Compose 依赖时，导出与 `.env` 一致的 `MYSQL_USER` / `MYSQL_PASSWORD`。`application-api.yml` 缺省密码是 `oj_password`，`.env.example` 是 `oj_password_change_me`。
6. A7 按 README 做 E1–E6；完整启动说明留给 A7。

## 与设计文档差异

相对本波次开工时的 P0 文档：

- `.env.example` 的 `MYSQL_HOST` / `REDIS_HOST` / `SANDBOX_BASE_URL` 改为本机默认值；容器内主机名由 Compose 覆盖。已回写 P0 §3.3、§9.3 与基线 §7.11。
- 三个后端共用一份 Dockerfile，而不是每模块一份。已回写 P0 §9.1。
- 运行镜像安装 `curl`。已回写 P0 §9.1 / §9.2。
- MySQL 健康检查改用 root + `127.0.0.1`，并加大 retries / start_period。已回写 P0 §9.2。
- 补充 `SANDBOX_PORT`，并要求 Compose 覆盖 Worker / Sandbox 的 `SERVER_PORT`。已回写 P0。

## 自测结果

环境：Windows，Docker Desktop 29.4.0，Compose v5.1.1。

```text
docker compose config --quiet
# 通过；服务：mysql redis api worker sandbox

docker compose up -d mysql redis
# redis: Up (healthy)，redis-cli ping -> PONG，6379 已映射
# mysql: 创建成功但启动失败
#   bind 0.0.0.0:3306 失败，本机 mysqld（MySQL Server 8.0）已占用 3306

mvn -f oj-judge-server/pom.xml -DskipTests package
# BUILD SUCCESS，三个应用模块均已 repackage 为可执行 jar

docker compose build api worker sandbox
# 三个镜像构建成功；运行镜像内 curl 8.18.0 可用

docker compose up -d --build
# 镜像可复用；sandbox 首次因 SERVER_PORT=8080 监听错端口
# 覆盖 SERVER_PORT=8090 后：Tomcat on 8090
# GET http://localhost:8090/health
#   {"status":"UP","service":"oj-judge-sandbox","docker":"NOT_CHECKED"}
# sandbox healthy
# mysql 仍因 3306 占用无法启动
# api / worker 因 depends_on mysql healthy 停留在 Created

git check-ignore -v .env
# .gitignore:5:.env
```

完整五服务 Compose 尚未验证通过。阻塞点是宿主机 3306，以及后续 API 所需的 8080。

## 遗留问题

- 本机 MySQL Server 8.0 占用 3306，Compose MySQL 8.4 未能映射该端口，因此本机 API / Worker 目前还不能连上项目约定的 Compose MySQL。
- 本机 8080 已被其他容器占用，完整启动 API 前需要释放或改宿主机占用。
- Docker Hub 默认镜像源 `docker.1ms.run` 拉取 `maven` / `eclipse-temurin` 失败；本机改用 `docker.m.daocloud.io` 拉取后再 tag 为官方名完成构建。这是本机网络问题，未改 Dockerfile 镜像名。
- API / Worker 的 Compose 健康检查尚未跑通，因为二者依赖 MySQL healthy。
- `.env.example` 与 API 配置缺省密码不一致，本地启动需要显式导出 `MYSQL_PASSWORD`。

## 下游接口

- 启动依赖：先 `cp .env.example .env`，再 `docker compose up -d mysql redis`。本机进程使用 `MYSQL_HOST=localhost`、`REDIS_HOST=localhost`。
- 容器内 API / Worker：`MYSQL_HOST=mysql`，`REDIS_HOST=redis`，`SANDBOX_BASE_URL=http://sandbox:8090`。
- Profile：Compose 分别为 `api`、`worker`、`sandbox`。
- 健康检查：
  - MySQL：`mysqladmin ping`
  - Redis：`redis-cli ping`
  - API：`curl -fsS http://localhost:8080/actuator/health`
  - Worker：`curl -fsS http://localhost:8081/actuator/health`
  - Sandbox：`curl -fsS http://localhost:8090/health`
- 当前已运行：Redis `localhost:6379` healthy；Sandbox `localhost:8090` healthy。
- A7 编写 README 时需写明：复制 `.env`、本机与容器主机名差异、Worker / Sandbox 的 `SERVER_PORT` 覆盖、默认密钥仅用于开发。
- 收口命令：宿主机释放 3306 / 8080 后执行 `docker compose up -d --build`。
