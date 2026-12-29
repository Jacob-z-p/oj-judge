# DOC 文档修订

## 目标

在开工写代码之前，修正开发文档中的路径错误、内部矛盾和验收口径不一致。只改文档，不实现业务代码，不初始化 git，不创建 Maven / 前端工程。

## 任务

按协调者 18 条裁定，修订：

- `AGENTS.md`
- `docs/oj-judge开发文档.md`
- `docs/p0-工程骨架详细开发文档.md`

并创建智能体过程文档目录与本任务记录。

## 修订过程

1. 阅读 `AGENTS.md`、基线文档、P0 详细文档，核对路径、错误码、Security、common 依赖、Worker Web、健康检查、Redis 镜像、Node、前端代理、Sandbox 端口、Compose 范围、CI 阶段、`.env` profile、镜像探测工具。
2. 按“P0 只做骨架、CI 放到 P4”的边界做最小修改，不改第一期业务需求本身。
3. 回写冲突句后，补 `docs/agents/` 约定与过程文档。

## 改动文件

| 文件 | 变更 |
| --- | --- |
| `AGENTS.md` | 基线与 P0 文档路径改为 `docs/` 下实际位置，并补充智能体目录约定 |
| `docs/oj-judge开发文档.md` | 修正 P0 内链、成功标准与 G6 的 P0 范围、目录树、Worker 端口、Sandbox 验收映射、§9.1 Compose 范围、CI 归入 P4、环境变量主机名与 profile、智能体目录约定 |
| `docs/p0-工程骨架详细开发文档.md` | 修正同目录内链、错误码全表、P0 Security 放行、common 的 `spring-web`、Worker 瘦 Web、`show-details=always`、`redis:7.4`、P5 改为 P2、Node 26/22、Vite 代理默认、8090 映射、`.gitignore` 含 `AGENTS.md`、`.env.example` profile 与主机名、镜像探测工具 |
| `docs/agents/README.md` | 新建：目录、命名与过程文档必备章节 |
| `docs/agents/p0/00-范围梳理与分工.md` | 新建：P0 分工与 18 条裁定 |
| `docs/agents/p0/DOC-文档修订.md` | 新建：本任务记录 |

## 与设计文档差异

无。本次就是把设计文档改到与已裁定口径一致。

## 自测结果

文档核对（未跑构建，因尚未创建工程）：

- `AGENTS.md` 指向 `docs/oj-judge开发文档.md` 与 `docs/p0-工程骨架详细开发文档.md`
- P0 文档内链改为同目录 `oj-judge开发文档.md`；基线 §9.1 内链改为同目录 `p0-工程骨架详细开发文档.md`
- 错误码改为完整表；P0 Security 概述与第 5.3 节一致
- common 允许 `spring-web`；Worker 统一为瘦 Web
- `show-details=always`；Redis 为 `redis:7.4`；无 P5
- Node 推荐 26、最低 22；前端默认 Vite 代理
- Sandbox 宿主机 `localhost:8090`，P0 映射 8090
- 基线端口表含 Worker 8081；`.gitignore` 要求含 `AGENTS.md`
- P0 Compose 含 Worker / Sandbox；前端 `pnpm dev`；CI 在 P4
- `.env.example` 不再共用 `SPRING_PROFILES_ACTIVE=api`
- 健康检查要求镜像内具备探测工具

## 遗留问题

- 仓库仍未 git init，按任务要求本次不初始化。
- A6 实现时需选定：在 JRE 镜像中安装 `curl`，或改用其他镜像内探测命令。
- Worker / Sandbox 的完整 `application.yml` 示例仍以要点列出，实现时按角色默认 profile 落地。

## 结果

18 条裁定均已写入对应文档。P0 仍只做工程骨架。可以按 `docs/agents/p0/00-范围梳理与分工.md` 进入 A0 及后续实现。

## 下游接口

- 实现智能体以修订后的基线与 P0 详细文档为准。
- 过程文档继续写在 `docs/agents/p0/`。
- 本任务开发文档路径：`docs/agents/p0/DOC-文档修订.md`。
