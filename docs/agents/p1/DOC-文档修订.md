# DOC 文档修订

## 目标

在 P1 开工写业务代码之前，修正开发文档中的缺漏、歧义和会误导实现的片段。只改文档，不实现 P1 业务代码，不提交 git，不 push。

明确不做：

- 登录、题目、前端页面等 P1 业务实现
- 修改 P0 已落地的 Java / Vue 代码
- 把第二期能力写进第一期范围

## 开发任务

对照基线、P0 详细文档、P1 详细文档和当前代码，找出 P1 实现前必须先改的文档问题，并回写对应章节。

## 开发过程

1. 阅读 `AGENTS.md`、基线、P0 / P1 详细文档、P0 过程文档，确认 P1 范围与 M2 出口。
2. 核对当前仓库：P0 骨架已落地，Flyway 仅 V1，Security 仍全放行，前端仅首页 ping。
3. 用 MyBatis-Plus 与 Spring Security 文档核对 P1 中的分页插件、JWT 编解码写法。
4. 将确认的问题回写 `docs/p1-账号与题目详细开发文档.md` 与 `docs/oj-judge开发文档.md`。

## 改动文件

| 文件 | 变更 |
| --- | --- |
| `docs/p1-账号与题目详细开发文档.md` | 升至 v1.1：分页插件改为显式 `MybatisPlusInterceptor`；澄清登录 `user` 字段；补充 `user` 保留字映射、`CurrentUser`、创建路由顺序、关闭默认 `UserDetailsService`；说明 `HomeView` 去留 |
| `docs/oj-judge开发文档.md` | 升至 v1.7：第 7.9 节补 `/` 重定向和 `/admin/problems/new` |
| 本文 `docs/agents/p1/DOC-文档修订.md` | 新建 |

## 发现的问题与处理

| 编号 | 问题 | 处理 |
| --- | --- | --- |
| D1 | P1 §4.4 只给出 `PaginationInnerInterceptor` Bean。Starter 虽可自动收集 InnerInterceptor，但若同时声明了 `MybatisPlusInterceptor` 就不会合并，分页会静默失效 | 已改为推荐显式 `MybatisPlusInterceptor.addInnerInterceptor(...)` |
| D2 | P1 §5.7 登录成功字段写成「额外返回 nickname 以外已有字段」，语义不清 | 已改为与基线示例对齐，并允许额外非敏感字段 |
| D3 | `user` 是 MySQL 保留字，P1 未写实体映射要求 | 已要求 `@TableName("`user`")` |
| D4 | 基线第 7.9 节未列 `/` 与 `/admin/problems/new`，P1 已补充但基线未回写 | 已回写基线第 7.9 节 |
| D5 | `/admin/problems/new` 若注册在 `:id` 之后会被当成题目 ID | 已在 P1 §8.1 写明注册顺序 |
| D6 | P0 引入 Security 后会打印 generated security password，P1 文档未要求关闭默认用户 | 已要求关闭默认 `UserDetailsService` 自动配置 |
| D7 | P1 §3.1 目录未列出 §5.6 的 `CurrentUser` | 已补进安全包清单 |
| D8 | P1 §3.3 未说明 P0 `HomeView` 去留 | 已允许保留但不挂默认路由，或删除页面文件 |

未改、留给实现阶段处理的项：

- 当前 `.env.example` 的 `JWT_SECRET=dev_jwt_secret_change_me` 只有 24 字节。P1 文档已要求实现时改为 `dev_jwt_secret_change_me_32bytes`，并补 `ADMIN_USERNAME` / `ADMIN_PASSWORD`。这是 P1 交付物，不是文档错误。
- `.env.example` 中 `SUBMIT_RATE_LIMIT=20` 与基线「默认每分钟 10 次」不一致。限流属于 P3，本轮不改。
- P0 前端路由注释把提交记录标成「P1」，实际提交页在 P2 / P3。P1 重写路由表时一并改正。

## 与设计文档差异

无。本次就是把设计文档改到可直接指导 P1 实现。

## 自测结果

- 已核对修订后的 P1 §4.4、§5.5、§5.7、§8.1 与基线 §7.9。
- 未跑构建，因本任务不改业务代码。

## 遗留问题

- P1 实现时必须同步改 `.env.example`、README、`docs/api.md`，本任务不提前改运行配置，避免与尚未落地的认证代码脱节。
- 本机 MySQL 宿主机映射为 3307，8080 需保持空闲。详见 P0 INT 文档。

## 下游接口

- P1 实现以修订后的 `docs/p1-账号与题目详细开发文档.md` v1.1 和基线 v1.7 为准。
- 过程文档目录：`docs/agents/p1/`。
- 分工见 [00-范围梳理与分工.md](00-范围梳理与分工.md)。
