# INT 集成收口

## 目标

收口 A2–A6 并行落地后的 P0 工作区：核对改动完整性、修复文档与配置冲突、处理本机端口占用，使 Compose 空系统可启动并交给 A7 验收。

明确不做：登录、题目、判题、业务表、Nginx、CI；不提交真实 `.env`；不卸载或改写用户本机 MySQL Server 8.0；不删除其他业务容器。

## 改动文件

- `oj-judge-server/oj-judge-api/src/main/resources/application-api.yml`
- `oj-judge-server/oj-judge-worker/src/main/resources/application-worker.yml`
- `oj-judge-server/oj-judge-sandbox/pom.xml`
- `docker-compose.yml`
- `.env.example`
- `docs/p0-工程骨架详细开发文档.md`
- `docs/oj-judge开发文档.md`
- `README.md`
- `docs/api.md`
- `oj-judge-web/README.md`
- 本文与 `docs/agents/p0/A7-README与M1验收.md`

本地 `.env` 仅本机使用，增加了 `MYSQL_PUBLISH_PORT=3307`，不入库。

## 集成核对

A2–A6 工作区改动齐全，模块边界未被互相覆盖：

- API：启动类、Security 放行、Flyway V1、Ping、Actuator、springdoc
- Worker：瘦 Web、8081、骨架日志、不消费队列
- Sandbox：`GET /health` 根 JSON、8090
- 前端：Vite 代理 `/api` → `localhost:8080`，首页 ping
- Compose：五服务、独立 profile、容器内 `mysql` / `redis`、Worker / Sandbox 覆盖 `SERVER_PORT`

并行改文档后的版本号是连贯的，没有互相回退：

- 基线开工时为 v1.2，A6 写入 v1.3，A4 写入 v1.4
- P0 详细文档开工时为 v1.2，随后按 A2 v1.3、A6 v1.4、A3 v1.5、A4 v1.6、A6 v1.7、A5 v1.8、A6 v1.9 递增
- 本次收口将基线升到 v1.5，P0 详细文档升到 v1.10

## 修复项

1. **数据库密码缺省不一致**  
   `.env.example` 为 `oj_password_change_me`，API / Worker 本地默认为 `oj_password`。已统一为 `oj_password_change_me`，并回写 P0 §5.2 / §6.3 与基线 §7.11。

2. **Sandbox 缺少 validation provider**  
   与 Worker 相同，common 的全局异常处理会触发 `NoProviderFoundException`。已为 sandbox 增加 `spring-boot-starter-validation`。

3. **宿主机端口映射写死**  
   Compose 增加 `MYSQL_PUBLISH_PORT` 等变量，默认仍是文档端口。容器内端口与服务名不变。

4. **README / api.md 缺失**  
   根 README 原先不存在；`docs/api.md` 只有占位句。已按 P0 §10.4 与 ping / health 契约补全。

## 端口处理

验收前占用情况：

| 端口 | 占用方 | 处理 |
| --- | --- | --- |
| 3306 | 本机 MySQL Server 8.0 服务 `MySQL80`，`mysqld` | 不停止、不改配置、不删数据。用文档账号 `oj` 与缺省密码探测，均 Access denied，无法复用该实例 |
| 6379 | 本项目 `oj-judge-redis-1` | 保留 |
| 8080 | 用户业务容器 `tms-nacos`（Compose 项目 `tms`，仅绑定 `127.0.0.1:8080`） | 不是本项目容器，不删除。P0 默认验收需要 8080，本次仅临时 `docker stop tms-nacos`，验收后恢复 |
| 8081 | 空闲 | 直接使用 |
| 8090 | 本项目 Sandbox | 保留 |
| 5173 | 空闲 | 前端 `pnpm dev` |

MySQL 替代方案：本机 `.env` 设置 `MYSQL_PUBLISH_PORT=3307`。Compose MySQL 映射 `3307->3306`，容器内 API / Worker 仍连 `mysql:3306`。用户 MySQL80 继续监听 3306。

8080 处理：第一次 `docker compose up` 时 API 绑定失败。临时停止 `tms-nacos` 后，需 `docker compose up -d --force-recreate api`，因为失败创建的容器没有端口映射，且当时出现过 `UnknownHostException: mysql`。重建后 API healthy。

未改用户 MySQL80 的 `my.ini`、服务状态或数据目录。

## 与设计文档差异

- 默认宿主机端口仍为 3306 / 6379 / 8080 / 8081 / 8090。仅增加可选映射变量，便于本机冲突。
- 本次验收机器因 MySQL80 占用，Compose MySQL 临时映射到 3307。这是环境替代，不是修改 P0 默认端口约定。

## 自测结果

- `mvn -f oj-judge-server/pom.xml test package` 成功
- `mvn -f oj-judge-server/pom.xml clean package -DskipTests` 成功
- Node 26.15.1 + pnpm 12.31.0 下 `pnpm -C oj-judge-web build` 成功
- `docker compose up -d --build` 后 mysql / redis / api / worker / sandbox 均为 healthy
- API health UP，含 db / redis；Sandbox `/health` 符合契约；Worker 8081 UP
- Swagger 可见 ping；前端 5173 首页 ping 成功

## 遗留问题

- 本机 3306 仍被 MySQL80 占用。继续使用 Compose MySQL 时需保持 `MYSQL_PUBLISH_PORT=3307`，或由用户自行决定是否释放 3306。
- 本机 8080 仍被 `tms-nacos` 需要。oj-judge API 与 TMS Nacos 不能同时占用 8080。
- 系统默认 Node 仍是 20；前端需要 Node 22+ / 26。
- Compose 使用 `.env` 中的 `dev_jwt_secret_change_me` 时，不会触发代码里针对 `CHANGE_ME_IN_ENV` 的 WARN。无环境变量、落到代码缺省占位时会 WARN。
- Boot 仍打印 generated security password；空 Mapper 包仍有警告。不影响 P0 放行。

## 下游接口

- 默认启动仍按 README：复制 `.env.example`，`docker compose up -d --build`，前端 `pnpm dev`。
- 本机若 3306 被占用，只改 `MYSQL_PUBLISH_PORT`，不要改容器内 `MYSQL_PORT=3306`。
- 本机进程若连接这套 Compose MySQL，宿主机端口要与 `MYSQL_PUBLISH_PORT` 一致。
- A7 验收记录见 [A7-README与M1验收.md](A7-README与M1验收.md)。
