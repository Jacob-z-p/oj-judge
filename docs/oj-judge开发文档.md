# oj-judge 在线判题系统开发文档

## 1. 文档信息与修订记录

| 项 | 内容 |
| --- | --- |
| 项目名称 | oj-judge |
| 文档类型 | 从 0 立项的专业开发文档 |
| 文档版本 | v1.11 |
| 编写日期 | 2026-12-28 |
| 目标读者 | 项目开发者、后续实现对照、简历与面试讲述 |
| 目标岗位 | Java 后端 / 全栈 |
| 文档状态 | 基线稿，作为第一期实现依据 |

### 1.1 修订记录

| 版本 | 日期 | 说明 |
| --- | --- | --- |
| v1.0 | 2026-12-28 | 完成需求、调研、选型、架构、详细设计、周期、计划、验收、风险与简历包装附录 |
| v1.1 | 2026-12-29 | 修正文档路径、P0 Compose 范围、Worker 端口、目录树、CI 阶段、Sandbox 验收端口与智能体文档目录约定 |
| v1.2 | 2026-12-29 | 补充统一响应成功文案、分页 `PageResult` 字段，以及 TraceId 使用无横线 UUID |
| v1.3 | 2026-12-29 | 明确 Compose 覆盖容器内主机名；本机 `.env` 默认 localhost；后端运行镜像安装 curl 做健康检查 |
| v1.4 | 2026-12-29 | 补充 Sandbox `GET /health` 的 P0 响应字段：`status`、`service`、`docker` |
| v1.5 | 2026-12-29 | 统一开发缺省 `MYSQL_PASSWORD`；说明本机端口占用时可用宿主机映射变量，不改容器内端口约定 |
| v1.6 | 2026-12-29 | 增加 P1 详细文档引用；补齐管理端题目详情、删除题目、修改密码接口，以及管理员引导环境变量 |
| v1.7 | 2026-12-29 | 补齐 P1 前端路由：`/` 重定向到题目列表，管理端创建页使用 `/admin/problems/new` |
| v1.8 | 2026-12-29 | 明确对外 JSON 中的雪花 ID 以字符串返回，避免 JavaScript 精度丢失 |
| v1.9 | 2026-12-29 | 业务表及字段补充数据库 COMMENT，已执行迁移不回改，由后续版本追加 |
| v1.10 | 2026-12-30 | 增加 P2 详细文档引用；统一限流所属阶段；补充判题租约恢复、沙箱输出上限与容器复用、多语言构建参数、统计口径和管理端提交路由 |
| v1.11 | 2026-12-30 | P2 收口：沙箱宿主机进程默认只监听回环；执行流程去掉「是否需要编译」分支，四种语言都经过编译或语法检查 |

### 1.2 阅读说明

本文按独立产品从 0 立项来写。业务闭环参考既有在线判题实践，包括用户、题目、提交、沙箱执行和结果回写；技术栈、架构边界、安全模型和工程化标准按当前主流方案重新确定。

第一期目标是做出可本地演示、可部署、可写进简历的完整判题系统。第二期能力只作为扩展路线，不进入第一期排期。

---

## 2. 项目概述

### 2.1 项目背景

在线判题系统（Online Judge，OJ）面向编程练习和算法训练。用户浏览题目、在线编写代码并提交后，系统在隔离环境中编译运行程序，再按测试用例、时间限制和内存限制给出判定结果。

这类系统同时覆盖三类工程问题：

1. **业务闭环**：账号、题目、提交、结果查询、权限和榜单。
2. **不可信代码执行**：用户代码必须在受控沙箱中运行，限制 CPU、内存、进程数、网络和文件系统。
3. **异步与稳定性**：编译运行耗时长，提交接口需要快速返回，判题任务需要排队、重试和失败可见。

oj-judge 把上述问题做成一套可独立部署的练习型 OJ，重点放在判题正确性、沙箱隔离和可讲述的工程决策上。

### 2.2 项目目标

| 编号 | 目标 | 衡量方式 |
| --- | --- | --- |
| G1 | 完成练习闭环 | 用户可注册登录、看题、提交代码并看到 AC / WA / TLE / MLE / RE / CE 等结果 |
| G2 | 提交接口快速返回 | 提交成功后立即返回 `submissionId`，判题在后台完成 |
| G3 | 代码在隔离环境执行 | 统一走 Docker 沙箱，限制资源并关闭网络 |
| G4 | 支持多语言 | 第一期支持 C++、Java、Python、Go |
| G5 | 权限与数据可见性清晰 | 普通用户只能看到自己的代码；管理员可管理题目和用户 |
| G6 | 可一键拉起 | 第一期完成时 Docker Compose 启动 Web、API、Worker、Sandbox、MySQL、Redis。P0 仅拉起 MySQL、Redis、API、Worker、Sandbox，前端用 `pnpm dev`，不含 Nginx |
| G7 | 可演示、可讲述 | 具备接口文档、演示数据和可复现的判题样例 |

### 2.3 用户角色

| 角色 | 说明 | 核心诉求 |
| --- | --- | --- |
| 访客 | 未登录用户 | 浏览公开题目列表和题面 |
| 普通用户 | 已注册并登录 | 做题、提交、查看自己的提交记录和个人资料 |
| 管理员 | 具备后台权限 | 管理用户、题目、测试用例、判题配置，查看全部提交 |
| 系统 | API、Worker、Sandbox | 接收提交、排队判题、执行代码、回写结果 |

封禁用户视为不可登录、不可提交的受限账号，账号状态标记为 `banned`。

### 2.4 成功标准

第一期完成时，系统需同时满足：

- 使用 Docker Compose 可在一台开发机上启动完整链路。P0 阶段 Compose 拉起 MySQL、Redis、API、Worker、Sandbox；前端 P0 不进 Compose，使用 `pnpm dev`；Nginx 不在 P0。
- 预置不少于 8 道演示题，覆盖输入输出、边界数据和至少两种语言的 AC / WA。
- 提交后 300ms 内返回 `submissionId`（本地环境、无排队积压时）。
- 普通提交在 Worker 空闲时，从入队到结果可见的中位耗时不超过 8 秒（单题用例数不超过 10）。
- 恶意样例（死循环、过量内存、fork 倾向、读宿主机敏感路径、访问外网）被判定为对应失败结果，且宿主机服务保持可用。
- 非本人且非管理员查询提交详情时，响应中不包含源代码。
- 提供 OpenAPI 文档、README 启动说明和演示账号。

### 2.5 术语

| 术语 | 含义 |
| --- | --- |
| 题目 Problem | 一道编程题，含题面、限制、用例和公开状态 |
| 提交 Submission | 用户针对某题提交的一次代码 |
| 判题 Judge | 编译、运行、比对输出并生成结论的过程 |
| 沙箱 Sandbox | 隔离执行用户代码的独立服务 |
| 用例 Test Case | 一组输入与期望输出 |
| Verdict | 判题结论，如 AC、WA、TLE |
| Worker | 消费判题队列并编排沙箱调用的进程 |

---

## 3. 项目需求

### 3.1 需求范围

#### 3.1.1 第一期必须交付

- 用户注册、登录、刷新令牌、退出、获取当前用户、修改个人资料
- 题目列表、关键词检索、标签筛选、题目详情
- 在线编码、选择语言、提交代码
- 异步判题、提交状态流转、提交记录列表和详情
- 管理端：用户管理、题目管理、用例与判题配置
- 基础榜单：按通过题数、提交数排序
- C++ / Java / Python / Go 判题
- Docker 沙箱隔离执行
- 提交限流、接口鉴权、统一错误码
- Docker Compose 部署与健康检查

#### 3.1.2 第二期扩展

- 比赛模式：报名、赛时提交、封榜
- 讨论区
- Special Judge
- 对象存储保存大型用例包
- 判题结果实时推送（SSE / WebSocket）
- 更细的题目难度、题解权限

#### 3.1.3 明确不做

第一期不纳入以下能力，避免范围发散：

- 微信登录、公众号消息
- Elasticsearch 帖子检索
- 多租户、班级教学后台
- 完整微服务拆分（Nacos、Gateway、多业务服务）
- 交互题、通信题、文件 IO 专项题
- 在线 IDE 的调试器、断点、LSP

### 3.2 功能需求

#### 3.2.1 用户与认证

| 编号 | 需求 | 验收标准 |
| --- | --- | --- |
| FR-U-01 | 用户使用用户名、密码注册 | 用户名唯一；密码长度 8 到 32；成功后可登录 |
| FR-U-02 | 用户使用用户名、密码登录 | 成功返回 access token 与 refresh token |
| FR-U-03 | access token 过期后可用 refresh token 续期 | 旧 refresh token 轮换失效 |
| FR-U-04 | 用户可退出登录 | 服务端使当前 refresh token 失效 |
| FR-U-05 | 登录用户可查看和修改昵称、简介 | 用户名不可自行修改 |
| FR-U-06 | 管理员可分页查询、禁用、启用用户 | 被禁用用户无法登录和提交 |
| FR-U-07 | 前端按登录态和角色控制页面访问 | 未登录访问受限页跳转登录页；权限不足进入无权限页 |

密码使用 BCrypt 存储。登录失败统一返回“用户名或密码错误”，避免暴露账号是否存在。

#### 3.2.2 题目

| 编号 | 需求 | 验收标准 |
| --- | --- | --- |
| FR-P-01 | 访客和用户可分页浏览已发布题目 | 列表展示题号、标题、难度、通过率、标签 |
| FR-P-02 | 支持按标题关键词和标签筛选 | 空结果返回空列表 |
| FR-P-03 | 用户可查看已发布题目详情 | 展示 Markdown 题面、输入输出说明、样例、时空限制 |
| FR-P-04 | 普通用户不可看到隐藏测试用例和参考答案 | 详情接口不返回 `judgeCases` 与 `answer` |
| FR-P-05 | 管理员可创建、编辑、发布、下架、删除题目 | 未发布题目对普通用户不可见 |
| FR-P-06 | 管理员可维护判题配置 | 可设置时间限制、内存限制、支持语言 |
| FR-P-07 | 管理员可维护测试用例 | 每题至少 1 组用例；支持设置样例是否对用户可见 |
| FR-P-08 | 题目通过数、提交数在判题结束后更新 | 同一用户同一题多次 AC 只增加一次通过人数口径需在实现中固定，并在接口文档中写明 |

第一期通过率按“通过提交数 / 总提交数”计算，接口以 0 到 1 的小数返回。提交数只统计进入 `FINISHED` 的提交，`SE` 不计入。通过人数如需单独统计，放入 `problem_accept` 表，避免列表查询扫提交表。

#### 3.2.3 提交与判题

| 编号 | 需求 | 验收标准 |
| --- | --- | --- |
| FR-S-01 | 登录用户可提交代码 | 校验题目存在且已发布、语言受支持、代码长度合法 |
| FR-S-02 | 提交接口立即返回 | 响应包含 `submissionId` 和初始状态 `PENDING` |
| FR-S-03 | 系统异步判题 | 状态按 `PENDING -> JUDGING -> FINISHED` 或 `FAILED` 流转 |
| FR-S-04 | 判题结论完整 | `verdict` 至少包含 AC、WA、TLE、MLE、RE、CE、OLE、SE |
| FR-S-05 | 用户可查看自己的提交列表和详情 | 详情含语言、状态、结论、耗时、内存、错误摘要 |
| FR-S-06 | 代码可见性受控 | 本人和管理员可见源代码；其他人不可见 |
| FR-S-07 | 用户可按题目、状态、语言筛选自己的提交 | 分页结果稳定 |
| FR-S-08 | 管理员可查看全部提交 | 可按用户、题目、结论筛选 |
| FR-S-09 | 同一用户提交频率受限 | 默认每分钟最多 10 次，超限返回 429 |
| FR-S-10 | 判题失败可重试 | 沙箱超时或内部错误进入有限次重试，最终标记 `SE` |

提交状态与判题结论分开存储：

- `status` 表示流程进度：`PENDING`、`JUDGING`、`FINISHED`、`FAILED`
- `verdict` 表示业务结论：`AC`、`WA`、`TLE`、`MLE`、`RE`、`CE`、`OLE`、`SE`

`FINISHED` 表示判题流程走完，具体对错看 `verdict`。`FAILED` 表示系统未能完成判题。

#### 3.2.4 沙箱执行

| 编号 | 需求 | 验收标准 |
| --- | --- | --- |
| FR-J-01 | 业务服务通过内部协议调用独立沙箱 | 沙箱不直接对公网暴露 |
| FR-J-02 | 沙箱完成保存代码、编译、运行、采集结果、清理 | 每次执行使用独立工作目录 |
| FR-J-03 | 运行阶段限制时间、内存、进程数 | 超限分别映射为 TLE、MLE、RE |
| FR-J-04 | 默认关闭网络、限制文件系统写范围 | 外网访问和越权读写失败 |
| FR-J-05 | 支持 C++、Java、Python、Go | 每种语言有固定编译和运行命令 |
| FR-J-06 | 输出长度受限 | 超过上限判定 OLE |
| FR-J-07 | 沙箱提供健康检查 | `GET /health` 返回可用状态 |

#### 3.2.5 榜单与个人统计

| 编号 | 需求 | 验收标准 |
| --- | --- | --- |
| FR-R-01 | 提供全站榜单 | 按通过题数降序，通过题数相同则提交数升序 |
| FR-R-02 | 用户可查看自己的通过题数和提交数 | 个人中心展示 |
| FR-R-03 | 题目列表展示通过率 | 无提交时通过率显示为 0 |

#### 3.2.6 管理端

| 编号 | 需求 | 验收标准 |
| --- | --- | --- |
| FR-A-01 | 管理员进入独立管理路由 | 普通用户访问返回无权限 |
| FR-A-02 | 管理员可管理用户状态 | 禁用后该用户现有 access token 在校验用户状态时被拒绝 |
| FR-A-03 | 管理员可预览题目的完整用例 | 普通用户接口无法拿到隐藏用例 |
| FR-A-04 | 管理操作写入审计日志 | 至少记录操作者、动作、对象、时间 |

### 3.3 非功能需求

| 编号 | 类别 | 要求 |
| --- | --- | --- |
| NFR-01 | 性能 | 题目列表 P95 小于 200ms；提交接口 P95 小于 300ms（本地、无积压） |
| NFR-02 | 并发 | 单 Worker 默认并发判题数为 2，可通过配置调整 |
| NFR-03 | 可用性 | API、Worker、Sandbox 均提供健康检查；Compose 依赖健康状态启动 |
| NFR-04 | 安全 | 密码 BCrypt；接口 JWT；沙箱隔离；管理接口二次鉴权；隐藏用例不出普通接口 |
| NFR-05 | 可靠性 | 提交先落库再入队；Worker 手动确认；失败可重试；进程重启后未确认消息可被重新消费 |
| NFR-06 | 可维护性 | 统一响应、全局异常、OpenAPI、分环境配置、Flyway 迁移 |
| NFR-07 | 可观测性 | 结构化日志带 `traceId`、`submissionId`；记录判题耗时和沙箱调用结果 |
| NFR-08 | 兼容性 | 前端支持最近两个正式版 Chrome / Edge |
| NFR-09 | 部署 | 开发与演示环境使用 Docker Compose；配置通过环境变量注入 |
| NFR-10 | 数据 | 核心表逻辑删除；关键写操作有事务边界 |

### 3.4 核心用例

#### UC-01 用户提交代码并获得结果

1. 用户打开已发布题目，选择语言并编写代码。
2. 前端调用提交接口。
3. API 校验权限、题目、语言和限流，写入 `PENDING` 提交，投递判题消息，返回 `submissionId`。
4. 前端跳转提交详情页并轮询状态。
5. Worker 将状态改为 `JUDGING`，读取题目用例，调用沙箱。
6. 判题器比对输出并检查时空限制，回写 `FINISHED` 与 `verdict`。
7. 前端展示结论、耗时、内存和错误摘要。

#### UC-02 管理员发布题目

1. 管理员创建题目，填写题面、标签、限制和支持语言。
2. 管理员录入样例和隐藏用例。
3. 管理员发布题目。
4. 普通用户可在列表中看到该题并提交。

#### UC-03 普通用户查看他人提交

1. 用户打开提交列表中的某条记录。
2. 若该记录属于他人，接口返回语言、结论、耗时、内存，不返回源代码。
3. 前端不展示代码编辑区。

### 3.5 业务规则

1. 未发布题目对普通用户表现为不存在。
2. 封禁用户的 access token 即使未过期，访问需登录接口时也被拒绝。
3. 代码最大长度为 64KB。
4. 单题默认时间限制 1000ms，内存限制 256MB，可按题覆盖。
5. Java 题默认时间限制可单独配置，避免把 JVM 启动成本误判为 TLE；第一期通过题目级时间限制解决，不再对所有 Java 提交统一加固定补偿。
6. 输出比对默认忽略行末空白和文末多余空行，保留行内空白差异。
7. 编译失败直接返回 CE，不再运行用例。
8. 任一用例失败即结束后续用例，并记录首个失败用例序号。管理员详情可看到失败用例编号，普通用户只看到结论和必要摘要。
9. 隐藏用例的输入输出不返回给普通用户。

---

## 4. 项目调研

### 4.1 调研目标

调研要回答四个问题：

1. 练习型 OJ 的最小完整闭环是什么。
2. 业界系统如何拆分业务、队列和沙箱。
3. 现有参考实现已经覆盖哪些能力，还有哪些缺口。
4. 第一期应把复杂度放在哪里，才能同时保证可完成和可讲述。

### 4.2 OJ 标准业务流程

```mermaid
flowchart LR
  Browse[浏览题目] --> Code[在线编码]
  Code --> Submit[提交代码]
  Submit --> Persist[提交落库]
  Persist --> Queue[进入判题队列]
  Queue --> Compile[编译]
  Compile --> Run[按用例运行]
  Run --> Compare[比对输出与资源]
  Compare --> WriteBack[回写结论]
  WriteBack --> Query[查询提交结果]
```

练习型 OJ 的关键体验是：提交动作要快，结果可以稍后出现。因此“接收提交”和“执行判题”必须拆开。

### 4.3 参照系统

| 系统 | 定位 | 可借鉴点 | 第一期取舍 |
| --- | --- | --- | --- |
| LeetCode | 商业练习平台 | 题面、在线编码、提交记录、结论反馈 | 借鉴交互，不追求其题库规模和商业功能 |
| Hydro | 开源 OJ | 业务与判题 Worker 分离，沙箱独立，支持水平扩展 | 借鉴协调者 + Worker 模型 |
| go-judge | 高性能沙箱 | namespace、cgroup、seccomp、统一执行 API | 作为沙箱设计参照，第一期自建 Docker 沙箱以便讲清隔离细节 |
| Judge0 | 代码执行 API | 多语言执行、Worker 扩展、资源限制 | 借鉴执行 API 边界；关注容器逃逸风险，默认收紧权限 |
| DOMJudge / isolate | 竞赛判题 | 严格资源限制、可复现计时 | 借鉴“先限制再运行”的原则，第一期不做竞赛级机时校准 |

调研结论：

- 业务系统和执行系统必须分开。业务系统负责账号、题目、提交和结论；执行系统只负责在限制条件下编译运行。
- 生产级 OJ 普遍采用队列 + Worker。Hydro 用任务队列把判题工作分发给 Worker，Worker 再调用 go-judge。
- 沙箱能力的核心是隔离和计量，页面功能再完整，执行层薄弱也会在面试中被追问。
- 直接接入 go-judge 能更快获得强隔离，但简历项目更需要能讲清“保存代码、编译、运行、采集、清理”和 Docker 限制项。因此第一期自建沙箱协议与 Docker 执行器，并把 go-judge 作为对照方案写入选型。

### 4.4 现有参考实现观察

既有实现已经具备练习型 OJ 的主路径：注册登录、题目管理、在线提交、独立沙箱、异步判题、角色权限。这些能力构成 oj-judge 的业务基线。

同时存在以下需要在重做中处理的问题：

| 观察 | 影响 | 重做策略 |
| --- | --- | --- |
| 后端停留在 Java 8 与 Spring Boot 2.7 | 与当前 Java 岗位技术栈差距明显 | 升级到 Java 21 与 Spring Boot 4.2 |
| 前端使用 Vue CLI 与 Vuex | 构建和状态管理偏旧 | 改为 Vite、Pinia、Vue Router |
| 沙箱 HTTP 入口默认走本地进程 | 隔离不足，恶意代码风险高 | 统一 Docker 执行，不提供本地进程降级 |
| 前端提供多种语言，执行层主要覆盖 Java | 演示时容易暴露能力缺口 | 第一期把 C++、Java、Python、Go 做成可验收能力 |
| 提交状态与对错结论混在流程状态中 | 查询和展示语义不清 | 拆分 `status` 与 `verdict` |
| 密码使用加盐 MD5 | 不符合当前安全基线 | 改为 BCrypt |
| 登录态依赖 Session | 前后端分离和多实例扩展成本更高 | 改为 JWT + Redis 保存 refresh token |
| 微服务版引入网关、注册中心和多服务 | 个人项目运维成本高，收益有限 | 第一期采用模块化单体 + 独立沙箱 + 可扩展 Worker |
| 帖子、微信、对象存储未形成前端闭环 | 功能面发散 | 第一期收缩到判题主链路 |

### 4.5 判题准确性要点

1. **时间计量**：优先使用沙箱返回的 CPU 时间或容器统计时间，同时保留墙钟时间作为兜底。题目限制比较 CPU 时间。
2. **内存计量**：使用沙箱采集的峰值内存，单位统一为 KB。
3. **输出比对**：先规范化再比较。默认规则是去除每行行末空白，并忽略文末多余空行。
4. **多语言差异**：编译型语言先编译再运行；解释型语言直接运行。各语言使用独立镜像或同一工具镜像中的对应工具链。
5. **失败短路**：出现 CE、首个 WA / TLE / MLE / RE / OLE 后停止后续用例，减少无效执行。
6. **系统错误与用户错误分离**：沙箱不可用、镜像缺失、内部异常记为 SE，避免把平台故障显示成用户程序错误。

### 4.6 安全要点

用户代码按不可信输入处理。第一期安全基线如下：

- 沙箱容器默认 `--network none`
- 根文件系统只读，仅指定的工作目录或临时目录可写
- 限制内存、CPU、PID 数、打开文件数和输出大小
- 以非 root 用户运行
- 禁止 privileged 作为默认运行方式
- 沙箱服务只监听内网，调用需携带内部凭证
- 执行结束后删除工作目录
- API 不把隐藏用例内容返回给普通用户
- 管理接口同时校验登录态和角色

Judge0 相关公开问题说明：只把代码放进容器并不足以构成完整隔离。oj-judge 第一期把 Docker 限制、非特权运行、网络关闭和只读根文件系统作为默认配置，并在风险章中记录后续可升级到更强隔离引擎。

### 4.7 调研结论

oj-judge 第一期采用：

- 前后端分离
- 模块化单体业务 API
- Redis Stream 异步判题
- 独立 Docker 沙箱
- 多语言执行
- JWT 鉴权与角色权限

该组合能覆盖简历所需的业务、安全和异步设计，同时保持个人开发可完成。

---

## 5. 项目选型

### 5.1 选型原则

1. 与 Java 后端 / 全栈岗位的主流技术栈对齐。
2. 优先选择仍在维护、文档完整、社区活跃的稳定版本。
3. 复杂度放在判题、沙箱和权限，基础设施数量保持克制。
4. 每项选型都要能说明替代方案和放弃原因。
5. 版本以 2026 年 12 月的稳定版本为基线，实施时允许升级同一主版本的补丁号。

### 5.2 总体技术栈

| 层次 | 选型 | 基线版本 |
| --- | --- | --- |
| 语言与运行时 | Java | 21 LTS |
| 后端框架 | Spring Boot | 4.2.1 |
| 安全 | Spring Security + JWT | 随 Boot 4.2 |
| 数据访问 | MyBatis-Plus | 3.5.19，使用 `mybatis-plus-spring-boot4-starter` |
| 数据库 | MySQL | 8.4 |
| 缓存与队列 | Redis | 7.4 |
| 迁移 | Flyway | 随 Boot 管理 |
| 接口文档 | springdoc-openapi | 3.3.1 |
| 前端框架 | Vue | 3.5.48 |
| 构建 | Vite | 8.4.6 |
| 路由 | Vue Router | 5.7.7 |
| 状态 | Pinia | 4.1.1 |
| UI | Element Plus | 2.14.10 |
| 编辑器 | Monaco Editor | 当前稳定版 |
| Markdown | markdown-it + 代码高亮 | 当前稳定版 |
| 前端运行时 | Node.js | 26 LTS |
| 包管理 | pnpm | 当前稳定版 |
| 沙箱 | Docker Engine + 自研执行服务 | Docker 26+（cgroup v2），客户端 docker-java 3.7.1 |
| 部署 | Docker Compose | Compose V2 |
| 反向代理 | Nginx | 当前稳定版 |

说明：立项讨论中曾以 Spring Boot 3 作为从 2.7 升级的参照。截至 2026 年 12 月，Spring Boot 3.5 已结束开源支持，当前开源支持线为 4.2.x，且官方提供 Java 17 到 27 的兼容范围。因此最终基线定为 Spring Boot 4.2.1 + Java 21。MyBatis-Plus 从 3.5.13 起提供 Boot 4 专用 starter；JSON 字段映射使用 `Jackson3TypeHandler`。Servlet MVC 启动器使用 `spring-boot-starter-webmvc`（Boot 4 中 `spring-boot-starter-web` 已弃用）。

### 5.3 后端选型

#### 5.3.1 语言与框架

| 候选 | 优点 | 约束 | 结论 |
| --- | --- | --- | --- |
| Java 21 + Spring Boot 4.2 | 与目标岗位匹配，生态完整，虚拟线程和现代安全组件可用 | 需要按 Boot 4 选择配套 starter | 采用 |
| Java 8 + Spring Boot 2.7 | 与旧参考实现一致 | 版本过旧，安全与生态落后 | 不采用 |
| Go | 适合高并发执行器 | 与本次目标岗位主栈不一致 | 不作为业务主栈 |

Java 21 作为 LTS，满足 Spring Boot 4.2 的运行要求。构建工具使用 Maven 3.9+。

#### 5.3.2 数据访问

| 候选 | 结论 |
| --- | --- |
| MyBatis-Plus | 采用。适合题目、提交这类明确 SQL 的业务，分页和逻辑删除成本低 |
| Spring Data JPA | 可作为替代，但复杂筛选和统计 SQL 的可控性较弱 |
| JdbcTemplate | 过于底层，样板代码多 |

分页插件需额外引入 `mybatis-plus-jsqlparser`。`MapperScan` 使用 `org.mybatis.spring.annotation.MapperScan`。

#### 5.3.3 认证

| 候选 | 结论 |
| --- | --- |
| JWT access token + Redis refresh token | 采用。适合前后端分离，便于 Worker 与 API 分离部署 |
| Spring Session + Redis | 旧方案可继续工作，但跨域和多端携带 Cookie 的处理更重 |
| 纯 JWT、服务端不保存状态 | 退出登录和封禁即时生效更难做 |

实现上使用 Spring Security 的无状态过滤链和 JWT 校验。access token 有效期 30 分钟，refresh token 有效期 7 天并在刷新时轮换。

#### 5.3.4 异步判题

| 候选 | 优点 | 约束 | 结论 |
| --- | --- | --- | --- |
| Redis Stream | 已有 Redis，支持消费组、确认、重试和积压观察 | 超大规模下能力弱于专业 MQ | 第一期采用 |
| RabbitMQ | 路由和死信模型成熟 | 多一个中间件，个人项目部署成本更高 | 作为后续扩展 |
| 进程内线程池 | 实现快 | 进程重启丢任务，难以水平扩展 | 仅可用于本地最小演示，不作为正式方案 |
| Kafka | 吞吐高 | 对练习型 OJ 过重 | 不采用 |

队列名约定：

- Stream：`oj:judge:stream`
- 消费组：`oj-judge-workers`
- 死信 Stream：`oj:judge:dlq`

### 5.4 前端选型

| 类别 | 候选对比 | 结论 |
| --- | --- | --- |
| 框架 | Vue 3 与 React 都可完成；本项目延续 Vue 生态，降低页面重做成本 | Vue 3.5 |
| 构建 | Vite 冷启动和热更新优于 Vue CLI | Vite 8 |
| 状态 | Pinia 是 Vue 3 官方推荐状态库，比 Vuex 更简洁 | Pinia 4 |
| 路由 | Vue Router 5 为当前稳定主版本，未使用文件路由时与 Vue Router 4 用法兼容 | Vue Router 5 |
| UI | Element Plus 适合管理端和表格表单；也可选 Arco / Naive UI | Element Plus |
| 编辑器 | Monaco 更接近 IDE 体验；CodeMirror 更轻 | Monaco Editor |
| 请求 | Axios 拦截器便于统一附加 token 和处理 401 | Axios |

前端通过路由 `meta.requiresAuth` 和 `meta.roles` 做页面级控制。真正的权限以服务端校验为准。

### 5.5 沙箱选型

| 候选 | 优点 | 约束 | 结论 |
| --- | --- | --- | --- |
| 自研 Docker 沙箱 | 隔离项可配置、可演示、便于面试展开 | 需要自己处理超时、清理和计量 | 第一期采用 |
| 本地进程 + 安全管理器 | 实现快 | 隔离弱，不适合作为默认执行方式 | 不采用，避免误在无隔离环境执行用户代码 |
| 直接集成 go-judge | 隔离和性能更强 | 项目亮点会变成“接入第三方引擎” | 作为调研对照和二期升级路径 |
| isolate | 竞赛场景成熟 | 安装和权限模型更重 | 不作为第一期默认方案 |

沙箱服务使用 Java 21 + Spring Boot 实现 HTTP 协议，通过 Docker Engine API 创建执行容器。这样业务栈保持统一，同时把执行风险隔离在独立进程和独立容器中。

语言镜像策略：

- 使用预构建工具镜像 `oj-judge/runtime:1.0`，内含 JDK 21、g++、Python 3、Go
- 每次提交在编译、运行阶段各创建一个短生命周期容器，通过命名卷子路径挂载本次工作目录
- 镜像在 Worker / Sandbox 宿主机预先拉取，避免判题时临时下载

### 5.6 存储与部署选型

| 类别 | 选型 | 理由 |
| --- | --- | --- |
| 主库 | MySQL 8.4 | 用户、题目、提交是典型关系数据 |
| 缓存 | Redis | 登录 refresh token、限流、题目列表缓存、判题队列共用 |
| 用例存储 | 第一期放 MySQL | 演示题用例规模小，减少组件 |
| 大型用例包 | 第二期再引入 MinIO | 避免第一期过早引入对象存储 |
| 部署 | Docker Compose | 一键拉起全部依赖，适合演示和简历展示 |
| 网关 | Nginx | 托管前端静态资源并反代 `/api` |

### 5.7 架构形态选型

| 候选 | 结论 |
| --- | --- |
| 模块化单体 API + 独立 Worker 进程 + 独立 Sandbox | 采用。边界清楚，部署数量可控 |
| 完整微服务：用户 / 题目 / 判题 / 网关 / 注册中心 | 第一期不采用。个人项目的服务治理成本高于收益 |
| API 进程内直接判题 | 不采用。提交接口会被编译运行阻塞 |

Worker 与 API 共用同一代码仓库和领域模型，通过启动参数决定进程角色：

- `oj-judge-api`：对外 HTTP
- `oj-judge-worker`：消费队列并执行判题编排
- `oj-judge-sandbox`：只负责执行代码

后续若提交量上升，可单独增加 Worker 副本，而不必先拆业务微服务。

### 5.8 选型决策摘要

1. 业务后端使用 Java 21 和 Spring Boot 4.2，对齐当前 Java 岗位技术栈。
2. 前端使用 Vue 3 + Vite + Pinia，替换旧的 Vue CLI 与 Vuex。
3. 认证使用 JWT，密码使用 BCrypt。
4. 异步判题使用 Redis Stream，提交先落库再入队。
5. 沙箱独立部署，使用 Docker 隔离，支持四种语言。
6. 第一期用模块化单体承载业务，用独立 Worker 和 Sandbox 承载执行链路。

---

## 6. 总体架构

### 6.1 系统上下文

```mermaid
flowchart LR
  User[用户浏览器] --> Nginx[Nginx]
  Nginx --> Web[oj-judge-web]
  Nginx --> Api[oj-judge-api]
  Api --> MySQL[(MySQL)]
  Api --> Redis[(Redis)]
  Worker[oj-judge-worker] --> Redis
  Worker --> MySQL
  Worker --> Sandbox[oj-judge-sandbox]
  Sandbox --> Docker[Docker Engine]
```

外部用户只访问 Nginx。API 负责业务；Worker 负责判题编排；Sandbox 负责执行。MySQL 保存业务数据，Redis 保存令牌、限流计数和判题队列。

### 6.2 逻辑模块

```mermaid
flowchart TB
  subgraph web [前端]
    Pages[页面与路由]
    Editor[Monaco 编辑器]
    AuthStore[登录态]
  end

  subgraph api [业务 API]
    AuthMod[认证模块]
    UserMod[用户模块]
    ProblemMod[题目模块]
    SubmitMod[提交模块]
    RankMod[榜单模块]
    AdminMod[管理模块]
  end

  subgraph judge [判题]
    QueueMod[队列投递与消费]
    JudgeMod[判题编排]
    StrategyMod[结果判定]
  end

  subgraph sandbox [沙箱]
    CompileMod[编译]
    RunMod[隔离运行]
    LimitMod[资源限制]
  end

  Pages --> AuthMod
  Pages --> ProblemMod
  Pages --> SubmitMod
  SubmitMod --> QueueMod
  QueueMod --> JudgeMod
  JudgeMod --> StrategyMod
  JudgeMod --> CompileMod
  CompileMod --> RunMod
  RunMod --> LimitMod
```

### 6.3 仓库结构

采用多模块仓库，便于一次克隆后本地启动：

```text
oj-judge/
  README.md
  .gitignore
  .env.example
  .editorconfig
  .gitattributes
  docker-compose.yml
  deploy/
    nginx/
    mysql/
    sandbox/
    judge-samples/
  oj-judge-web/
  oj-judge-server/
    pom.xml
    Dockerfile
    oj-judge-common/
    oj-judge-api/
    oj-judge-worker/
    oj-judge-sandbox/
  docs/
    oj-judge开发文档.md
    p0-工程骨架详细开发文档.md
    p1-账号与题目详细开发文档.md
    p2-沙箱与判题详细开发文档.md
    api.md
    agents/
```

智能体过程文档目录约定为 `docs/agents/p0/`、`docs/agents/p1/`、`docs/agents/p2/`。`AGENTS.md` 仅本地保留，不进入远程仓库，因此不列入上表。

模块职责：

| 模块 | 职责 |
| --- | --- |
| `oj-judge-web` | 用户端与管理端页面 |
| `oj-judge-common` | 统一响应、错误码、枚举、队列常量、沙箱协议对象、工具类；可依赖最小 Web 能力以放置 TraceId 过滤与全局异常处理 |
| `oj-judge-api` | 对外 REST API、鉴权、落库、入队 |
| `oj-judge-worker` | 消费 Redis Stream、编排判题、回写结果 |
| `oj-judge-sandbox` | 编译运行用户代码并返回执行指标 |

### 6.4 判题时序

```mermaid
sequenceDiagram
  participant FE as 前端
  participant API as API
  participant DB as MySQL
  participant MQ as RedisStream
  participant WK as Worker
  participant SB as Sandbox

  FE->>API: POST /api/submissions
  API->>API: 鉴权、限流（P3 起）、校验题目和语言
  API->>DB: 写入 PENDING 提交
  API->>MQ: XADD 提交编号
  API-->>FE: 返回 submissionId
  WK->>MQ: XREADGROUP 拉取任务
  WK->>DB: 状态改为 JUDGING
  WK->>DB: 读取题目、用例、代码
  WK->>SB: POST /internal/execute
  SB-->>WK: 返回编译运行结果
  WK->>WK: 比对输出并生成 verdict
  WK->>DB: 回写 FINISHED 与 judgeInfo
  WK->>MQ: XACK
  FE->>API: GET /api/submissions/{id}
  API-->>FE: 返回状态与结论
```

### 6.5 部署拓扑

```mermaid
flowchart TB
  subgraph host [演示主机]
    NginxC[nginx:80]
    WebC[web]
    ApiC[api:8080]
    WorkerC[worker]
    SandboxC[sandbox:8090]
    MySQLC[mysql:3306]
    RedisC[redis:6379]
    DockerSock[Docker Socket]
  end

  NginxC --> WebC
  NginxC --> ApiC
  ApiC --> MySQLC
  ApiC --> RedisC
  WorkerC --> MySQLC
  WorkerC --> RedisC
  WorkerC --> SandboxC
  SandboxC --> DockerSock
```

端口约定：

| 服务 | 容器端口 | 宿主机暴露 |
| --- | --- | --- |
| Nginx | 80 | 80（P4 起；P0 不部署 Nginx） |
| API | 8080 | 仅内网，或开发时 8080 |
| Worker | 8081 | 开发时可暴露，供健康检查 |
| Sandbox | 8090 | 不暴露到公网；P0 映射到宿主机以便验收 `http://localhost:8090/health`，P2 起宿主机映射只绑定 `127.0.0.1`。宿主机 `java -jar` 默认只监听回环，Compose 容器内监听 `0.0.0.0`，网络内使用 `sandbox:8090` |
| MySQL | 3306 | 开发时可暴露。若本机已有 MySQL 占用 3306，可用 `MYSQL_PUBLISH_PORT` 改宿主机映射，容器内仍为 3306 |
| Redis | 6379 | 开发时可暴露 |
| 前端开发服务 | 5173 | 仅本地开发；P0 前端不进入 Compose |

Sandbox 需要访问 Docker Engine。Compose 中通过挂载 Docker Socket 实现，并限制该容器的网络暴露面。生产演示环境只把 80 端口对外打开。P0 不挂载 Docker Socket，也不部署 Nginx。

### 6.6 进程角色

同一后端工程通过 `spring.profiles.active` 和启动模块区分角色：

- `api`：加载 Web、Security、业务 Controller
- `worker`：不对外提供业务 API，只启动队列消费者和健康检查
- `sandbox`：独立应用，只提供内部执行接口

这样可以在一台机器上用三个容器运行，也可以把 Worker 扩成多个副本。

---

## 7. 详细设计

### 7.1 模块职责

#### 7.1.1 认证模块

- 注册、登录、刷新、退出
- 签发和校验 JWT
- 将 refresh token 的哈希写入 Redis
- 读取用户状态，拒绝 `banned` 用户

#### 7.1.2 用户模块

- 当前用户资料查询与修改
- 管理员分页查询用户、修改角色和状态
- 个人统计：通过题数、提交数

#### 7.1.3 题目模块

- 公开列表、详情
- 管理端创建、编辑、发布、下架
- 用例与判题配置维护
- 列表缓存，题目更新后失效

#### 7.1.4 提交模块

- 创建提交、限流、入队
- 提交列表与详情
- 按角色裁剪源代码和失败用例细节

#### 7.1.5 判题模块

- 消费任务、更新状态
- 调用沙箱
- 按语言选择运行参数
- 生成 verdict 并更新题目统计

#### 7.1.6 沙箱模块

- 接收内部执行请求
- 准备工作目录
- 编译与运行
- 采集时间、内存、输出、退出码
- 清理现场

### 7.2 权限模型

| 资源 | 访客 | 普通用户 | 管理员 |
| --- | --- | --- | --- |
| 已发布题目列表 / 详情 | 允许 | 允许 | 允许 |
| 未发布题目 | 拒绝 | 拒绝 | 允许 |
| 提交代码 | 拒绝 | 允许 | 允许 |
| 自己的提交详情含代码 | 拒绝 | 允许 | 允许 |
| 他人提交详情含代码 | 拒绝 | 拒绝 | 允许 |
| 他人提交的结论信息 | 拒绝 | 允许查看公开字段 | 允许 |
| 用户管理、题目管理 | 拒绝 | 拒绝 | 允许 |
| 榜单 | 允许 | 允许 | 允许 |

前端路由守卫只负责体验层跳转。所有写接口和敏感读接口都在服务端再次校验。

### 7.3 数据库设计

数据库名：`oj_judge`。字符集：`utf8mb4`。引擎：InnoDB。主键统一使用 `BIGINT` 雪花 ID 或号段 ID，避免暴露自增规模。时间字段使用 `DATETIME(3)`。雪花 ID 超出 JavaScript 安全整数，对外 JSON 中的主键与 `createdBy` 以字符串返回，前端按字符串处理。业务表及字段均应带中文 `COMMENT`，说明与本节字段表一致。已执行的 Flyway 脚本不回改，注释变更追加新版本。

#### 7.3.1 `user`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| username | VARCHAR(32) | 唯一用户名 |
| password_hash | VARCHAR(100) | BCrypt 哈希 |
| nickname | VARCHAR(32) | 昵称 |
| bio | VARCHAR(256) | 简介 |
| role | VARCHAR(16) | `user` / `admin` |
| status | VARCHAR(16) | `active` / `banned` |
| solved_count | INT | 通过题数 |
| submit_count | INT | 提交数 |
| created_at | DATETIME(3) | 创建时间 |
| updated_at | DATETIME(3) | 更新时间 |
| deleted | TINYINT | 逻辑删除 |

索引：`uk_username(username)`，`idx_role_status(role, status)`。

#### 7.3.2 `problem`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| title | VARCHAR(128) | 标题 |
| slug | VARCHAR(128) | 可读标识，可选 |
| difficulty | VARCHAR(16) | `easy` / `medium` / `hard` |
| tags | JSON | 标签数组 |
| statement_md | MEDIUMTEXT | Markdown 题面 |
| input_desc | TEXT | 输入说明 |
| output_desc | TEXT | 输出说明 |
| samples | JSON | 对用户可见样例 |
| answer_md | MEDIUMTEXT | 参考说明，仅管理端 |
| time_limit_ms | INT | 时间限制 |
| memory_limit_kb | INT | 内存限制 |
| languages | JSON | 支持语言 |
| status | VARCHAR(16) | `draft` / `published` / `archived` |
| submit_count | INT | 提交数 |
| accept_count | INT | 通过提交数 |
| created_by | BIGINT | 创建人 |
| created_at | DATETIME(3) | 创建时间 |
| updated_at | DATETIME(3) | 更新时间 |
| deleted | TINYINT | 逻辑删除 |

索引：`idx_status_updated(status, updated_at)`，`idx_difficulty(difficulty)`。

#### 7.3.3 `problem_case`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| problem_id | BIGINT | 题目 ID |
| seq | INT | 用例序号 |
| input_data | MEDIUMTEXT | 输入 |
| output_data | MEDIUMTEXT | 期望输出 |
| sample | TINYINT | 是否样例 |
| score | INT | 预留分值，第一期按全对通过 |
| created_at | DATETIME(3) | 创建时间 |

索引：`uk_problem_seq(problem_id, seq)`。

用例独立成表，避免把全部隐藏数据塞进题目详情 JSON，也便于按序号短路判题。

#### 7.3.4 `submission`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| problem_id | BIGINT | 题目 ID |
| user_id | BIGINT | 用户 ID |
| language | VARCHAR(16) | `cpp` / `java` / `python` / `go` |
| code | MEDIUMTEXT | 源代码 |
| status | VARCHAR(16) | 流程状态 |
| verdict | VARCHAR(16) | 判题结论，未完成时为空 |
| time_used_ms | INT | 耗时 |
| memory_used_kb | INT | 内存 |
| failed_case_seq | INT | 首个失败用例 |
| message | VARCHAR(512) | 错误摘要 |
| judge_info | JSON | 详细判题信息 |
| retry_count | INT | 重试次数 |
| dispatch_at | DATETIME(3) | `PENDING` 状态下一次由 Worker 投递的时间 |
| claimed_at | DATETIME(3) | 本次领取时间 |
| lease_token | CHAR(32) | 本次领取的租约令牌 |
| created_at | DATETIME(3) | 提交时间 |
| judged_at | DATETIME(3) | 判题完成时间 |

索引：

- `idx_user_created(user_id, created_at)`
- `idx_problem_created(problem_id, created_at)`
- `idx_status_created(status, created_at)`
- `idx_user_problem(user_id, problem_id)`
- `idx_status_dispatch(status, dispatch_at)`
- `idx_created(created_at)`

`judge_info` 只保存本次限制、编译错误和各用例的结论、耗时、内存，不保存用例输入输出和程序输出。

#### 7.3.5 `problem_accept`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| user_id | BIGINT | 用户 ID |
| problem_id | BIGINT | 题目 ID |
| first_accepted_at | DATETIME(3) | 首次通过时间 |

主键：`(user_id, problem_id)`。用于通过题数和榜单，避免重复 AC 造成统计膨胀。

#### 7.3.6 `admin_audit_log`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | 主键 |
| operator_id | BIGINT | 操作者 |
| action | VARCHAR(64) | 动作 |
| target_type | VARCHAR(32) | 对象类型 |
| target_id | BIGINT | 对象 ID |
| detail | JSON | 摘要 |
| created_at | DATETIME(3) | 时间 |

#### 7.3.7 ER 关系

```mermaid
erDiagram
  USER ||--o{ SUBMISSION : submits
  PROBLEM ||--o{ SUBMISSION : has
  PROBLEM ||--o{ PROBLEM_CASE : contains
  USER ||--o{ PROBLEM_ACCEPT : solves
  PROBLEM ||--o{ PROBLEM_ACCEPT : acceptedBy
  USER ||--o{ ADMIN_AUDIT_LOG : operates
```

### 7.4 核心接口

统一前缀：`/api`。统一响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

成功时 `code = 0`，`message` 固定为 `ok`。业务错误使用非 0 `code`，HTTP 状态码与错误类型对应：400 参数错误、401 未登录、403 无权限、404 不存在、429 限流、500 系统错误。完整错误码见第 7.10 节。

分页接口的 `data` 使用：

```json
{
  "list": [],
  "total": 0,
  "page": 1,
  "pageSize": 20
}
```

请求链路追踪使用响应头 `X-Trace-Id`。入站缺失该头时，服务端生成无横线 UUID（32 位）。

#### 7.4.1 认证

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 否 | 注册 |
| POST | `/api/auth/login` | 否 | 登录 |
| POST | `/api/auth/refresh` | refresh token | 刷新令牌 |
| POST | `/api/auth/logout` | 是 | 退出 |
| GET | `/api/auth/me` | 是 | 当前用户 |

登录成功响应示例：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "accessToken": "...",
    "refreshToken": "...",
    "expiresIn": 1800,
    "user": {
      "id": "1001",
      "username": "alice",
      "nickname": "Alice",
      "role": "user"
    }
  }
}
```

#### 7.4.2 题目

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/problems` | 否 | 公开题目分页 |
| GET | `/api/problems/{id}` | 否 | 公开题目详情 |
| GET | `/api/admin/problems` | 管理员 | 管理端题目分页 |
| GET | `/api/admin/problems/{id}` | 管理员 | 管理端题目详情，含参考说明与全部用例 |
| POST | `/api/admin/problems` | 管理员 | 创建题目 |
| PUT | `/api/admin/problems/{id}` | 管理员 | 更新题目 |
| POST | `/api/admin/problems/{id}/publish` | 管理员 | 发布 |
| POST | `/api/admin/problems/{id}/archive` | 管理员 | 下架 |
| DELETE | `/api/admin/problems/{id}` | 管理员 | 逻辑删除题目 |
| PUT | `/api/admin/problems/{id}/cases` | 管理员 | 覆盖保存用例 |

公开详情不返回隐藏用例和参考说明。`samples` 只包含 `sample = 1` 的用例。

#### 7.4.3 提交

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/submissions` | 是 | 提交代码 |
| GET | `/api/submissions` | 是 | 本人提交分页 |
| GET | `/api/submissions/{id}` | 是 | 提交详情 |
| GET | `/api/admin/submissions` | 管理员 | 全站提交分页 |

提交请求：

```json
{
  "problemId": "2001",
  "language": "cpp",
  "code": "#include <iostream>\nint main(){return 0;}"
}
```

提交响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "submissionId": "3001",
    "status": "PENDING"
  }
}
```

详情中的 `code` 和错误摘要仅在本人或管理员访问时返回，`failedCaseSeq` 和 `judgeInfo` 仅管理员可见。运行阶段的错误摘要使用固定文案，不返回原始 `stderr`。

#### 7.4.4 榜单与用户

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/rankings` | 否 | 全站榜单 |
| GET | `/api/users/{id}/profile` | 否 | 公开资料与统计 |
| PATCH | `/api/users/me` | 是 | 修改个人资料 |
| POST | `/api/users/me/password` | 是 | 修改当前用户密码 |
| GET | `/api/admin/users` | 管理员 | 用户分页 |
| PATCH | `/api/admin/users/{id}/status` | 管理员 | 启用或禁用 |

#### 7.4.5 沙箱内部接口

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| GET | `/health` | 内网 | 健康检查 |
| POST | `/internal/execute` | 内部凭证 | 执行代码 |

P0 健康响应为根 JSON，不使用业务 `Result` 信封：

```json
{
  "status": "UP",
  "service": "oj-judge-sandbox",
  "docker": "NOT_CHECKED"
}
```

P0 不实现 `POST /internal/execute`。P2 起 `docker` 返回真实探测结果 `UP`、`DOWN` 或 `IMAGE_MISSING`。执行接口成功时同样使用根 JSON，失败时使用 `Result` 信封。

执行请求：

```json
{
  "submissionId": "3001",
  "language": "cpp",
  "code": "...",
  "timeLimitMs": 1000,
  "memoryLimitKb": 262144,
  "cases": [
    { "seq": 1, "input": "1 2\n", "outputLimitBytes": 1048576 }
  ]
}
```

执行响应：

```json
{
  "compile": {
    "success": true,
    "message": ""
  },
  "results": [
    {
      "seq": 1,
      "status": "OK",
      "stdout": "3\n",
      "stderr": "",
      "timeUsedMs": 12,
      "memoryUsedKb": 2048,
      "exitCode": 0
    }
  ]
}
```

`results[].status` 取 `OK`、`TLE`、`MLE`、`OLE`、`RE`，遇到首个非 `OK` 结果即停止。`outputLimitBytes` 由 Worker 按期望输出大小计算。

沙箱只负责执行，不负责比对期望输出。比对由 Worker 完成，这样沙箱保持通用，隐藏答案也不会进入执行容器日志。

### 7.5 状态机

```mermaid
stateDiagram-v2
  [*] --> PENDING: 提交落库
  PENDING --> JUDGING: Worker 领取任务
  JUDGING --> FINISHED: 判题完成
  JUDGING --> PENDING: 可重试失败或租约过期且未超次数
  JUDGING --> FAILED: 超过重试次数或不可重试
  FAILED --> [*]
  FINISHED --> [*]
```

约束：

- 只有 `PENDING` 可被领取。
- 领取时使用数据库条件更新：`UPDATE submission SET status='JUDGING' WHERE id=? AND status='PENDING'`。更新行数为 0 则放弃，防止重复判题。
- 回写结果与 `XACK` 的顺序是：先回写数据库，再确认消息。若确认前进程崩溃，消息可再次投递；再次消费时若状态已是 `FINISHED`，直接确认并跳过。
- 领取时写入租约令牌，后续回写必须匹配该令牌。Worker 崩溃导致租约过期的任务按可重试失败回收。
- 落库后入队失败不向用户报错，由 Worker 扫描到期的 `PENDING` 任务补投。

### 7.6 判题规则

#### 7.6.1 语言配置

| 语言 | 源文件 | 编译 | 运行 |
| --- | --- | --- | --- |
| cpp | `main.cpp` | `g++ -O2 -std=c++17 -o main main.cpp` | `./main` |
| java | `Main.java` | `javac -encoding UTF-8 -proc:none Main.java` | `java -Xmx{memory}k -cp /workspace Main` |
| python | `main.py` | 语法检查（只编译不执行） | `python3 -I -B main.py` |
| go | `main.go` | `go build -o main main.go` | `./main` |

Java 源文件类名固定为 `Main`，不声明 `package`。前端提交前提示该约定。Java 在堆上限之外预留 JVM 开销。Go 编译使用 `GO111MODULE=off`、`CGO_ENABLED=0` 和独立的可写构建缓存。完整参数见 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md) 第 5.7 节。

#### 7.6.2 判定顺序

1. 编译失败：`CE`
2. 运行超时：`TLE`
3. 内存超限或运行时报告内存不足：`MLE`
4. 输出超限：`OLE`
5. 非 0 退出、信号终止或进程数超限：`RE`
6. 输出与期望不一致：`WA`
7. 全部用例通过：`AC`
8. 沙箱或系统异常：`SE`

时间比较使用该次提交所有用例中的最大耗时。内存比较使用最大峰值内存。

#### 7.6.3 输出规范化

- 将 `\r\n` 统一为 `\n`
- 去掉每一行末尾空格和制表符
- 去掉文本末尾多余空行
- 其余内容按精确匹配比较

第一期不做浮点误差比较和 Special Judge。

### 7.7 沙箱设计

#### 7.7.1 执行流程

```mermaid
flowchart TD
  Recv[接收执行请求] --> Workdir[创建独立工作目录]
  Workdir --> Save[写入源文件]
  Save --> Compile[容器内编译或语法检查]
  Compile --> CompileOk{编译成功}
  CompileOk -->|否| ReturnCE[返回编译失败]
  CompileOk -->|是| RunLoop[按用例运行]
  RunLoop --> Collect[采集输出与资源]
  Collect --> Cleanup[销毁容器并删除目录]
  Cleanup --> Resp[返回执行结果]
  ReturnCE --> Cleanup
```

#### 7.7.2 容器限制

每次提交在编译阶段和运行阶段各创建一个容器，同一提交的用例串行复用运行容器，用例之间清理残留进程和临时文件。建议默认参数：

| 限制项 | 默认值 |
| --- | --- |
| 网络 | `none` |
| 内存 | 题目限制，另加少量运行时开销上限 |
| CPU | 1.0 |
| PID 数 | 64 |
| 用户 | 用户代码以非 root 运行；容器内运行器仅保留切换用户和终止进程所需的权限 |
| 根文件系统 | 只读 |
| 可写目录 | 编译阶段 `/workspace` 与 `/tmp`；运行阶段仅限额的 `/tmp` |
| 运行超时 | CPU 时间为题目限制，墙钟时间为 2 倍限制 + 1 秒 |
| 输出上限 | 按期望输出大小计算，单用例 1MB 到 16MB |

编译阶段使用更宽松的时间和内存，避免把编译成本计入用户程序限制。运行阶段严格执行题目限制。

#### 7.7.3 内部调用安全

- Worker 调用 Sandbox 时携带 `X-Internal-Token`
- Sandbox 校验 token，拒绝缺失或错误凭证
- Sandbox 不提供面向浏览器的跨域配置
- 执行日志记录 `submissionId`、语言、耗时和结果状态，不记录完整隐藏用例

### 7.8 缓存、限流与幂等

| 场景 | 方案 |
| --- | --- |
| 题目列表 | Redis 缓存 30 秒，题目发布或更新后删除对应 key |
| 提交限流 | Redis 计数器，key 为 `oj:rl:submit:{userId}`，窗口 60 秒 |
| refresh token | Redis 保存 token 哈希，退出和轮换时删除 |
| 判题领取 | 数据库状态条件更新保证同一提交不会被两个 Worker 同时执行 |
| 重复提交 | 第一期允许同一用户连续提交，靠限流保护；不做代码内容去重 |

### 7.9 前端页面

| 页面 | 路由 | 权限 |
| --- | --- | --- |
| 首页 | `/` | 公开。P1 起重定向到 `/problems` |
| 题目列表 | `/problems` | 公开 |
| 题目详情 / 做题 | `/problems/:id` | 公开浏览，提交需登录 |
| 提交记录 | `/submissions` | 登录 |
| 提交详情 | `/submissions/:id` | 登录 |
| 榜单 | `/rankings` | 公开 |
| 登录 | `/login` | 公开 |
| 注册 | `/register` | 公开 |
| 个人中心 | `/profile` | 登录 |
| 管理首页 | `/admin` | 管理员 |
| 题目管理 | `/admin/problems` | 管理员 |
| 题目创建 | `/admin/problems/new` | 管理员。P1 实现补充，须注册在 `/admin/problems/:id` 之前 |
| 题目编辑 | `/admin/problems/:id` | 管理员 |
| 提交管理 | `/admin/submissions` | 管理员。详情复用 `/submissions/:id` |
| 用户管理 | `/admin/users` | 管理员 |
| 无权限 | `/forbidden` | 公开 |

做题页采用左右布局：左侧题面，右侧语言选择和 Monaco 编辑器。提交后进入详情页，每 1.5 秒轮询一次，直到状态变为 `FINISHED` 或 `FAILED`，最长轮询 60 秒。

### 7.10 错误码

| code | 含义 |
| --- | --- |
| 0 | 成功 |
| 40000 | 参数错误 |
| 40100 | 未登录或令牌无效 |
| 40101 | 用户名或密码错误 |
| 40300 | 无权限 |
| 40301 | 账号已禁用 |
| 40400 | 资源不存在 |
| 40900 | 用户名已存在 |
| 42900 | 提交过于频繁 |
| 50000 | 系统错误 |
| 50010 | 判题服务暂不可用 |

### 7.11 配置项

关键配置通过环境变量注入：

| 变量 | 说明 |
| --- | --- |
| `MYSQL_HOST` / `MYSQL_PASSWORD` | 数据库连接。本地进程与 `.env.example` 使用 `localhost`，Compose 为 API / Worker 覆盖为 `mysql`。开发缺省密码与 `.env.example` 一致，为 `oj_password_change_me` |
| `REDIS_HOST` / `REDIS_PASSWORD` | Redis 连接。本地进程与 `.env.example` 使用 `localhost`，Compose 为 API / Worker 覆盖为 `redis` |
| `JWT_SECRET` | JWT 签名密钥。HS256 要求 UTF-8 长度不少于 32 字节 |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | 启动时若不存在则创建的管理员账号；已存在则不覆盖密码 |
| `INTERNAL_TOKEN` | Worker 调用 Sandbox 的凭证 |
| `SANDBOX_BASE_URL` | 沙箱地址 |
| `JUDGE_CONCURRENCY` | Worker 并发数 |
| `JUDGE_MAX_RETRIES` | 判题最大重试次数，默认 2 |
| `SANDBOX_CONCURRENCY` / `SANDBOX_RUNTIME_IMAGE` | 沙箱并发数与运行时镜像 |
| `SUBMIT_RATE_LIMIT` | 每分钟提交上限 |

仓库只保留 `.env.example`，真实密钥不入库。`SPRING_PROFILES_ACTIVE` 由各进程或 Compose 服务单独设置（`api` / `worker` / `sandbox`），不要让所有服务共用 `api`。

---

## 8. 开发周期

### 8.1 估算前提

- 开发形态：单人项目
- 全职节奏：每周 5 天，每天有效开发 6 小时
- 第一期范围以第 3 章必须交付项为准
- 开发者具备 Java、Vue、MySQL、Redis、Docker 基础
- 不含求职投递和简历排版时间

### 8.2 总体周期

| 节奏 | 周期 | 说明 |
| --- | --- | --- |
| 全职 | 12 周 | 推荐节奏，含联调、安全和演示打磨 |
| 兼职 | 20 到 24 周 | 按每周 12 到 15 小时折算 |
| 压缩演示版 | 8 周 | 仅保留单语言和最小管理端，不作为正式目标 |

正式排期按 **12 周全职** 执行。第 11、12 周用于稳定性、演示数据和文档收口，不安排新的大功能。

### 8.3 阶段划分

| 阶段 | 周次 | 目标 | 阶段出口 |
| --- | --- | --- | --- |
| P0 立项与骨架 | 第 1 周 | 仓库、规范、Compose、空服务可启动 | 健康检查全部通过 |
| P1 账号与题目 | 第 2 到 4 周 | 登录、权限、题目浏览与管理 | 管理员可发布题目，用户可看题 |
| P2 沙箱与判题 | 第 5 到 8 周 | 多语言执行、异步判题、提交查询 | 四种语言可 AC / WA |
| P3 体验与管理闭环 | 第 9 到 10 周 | 榜单、限流、管理端完善、前端打磨 | 主流程可完整演示 |
| P4 验收与包装 | 第 11 到 12 周 | 测试、安全样例、文档、演示数据、CI、Nginx 与前端产物部署 | 达到第 2.4 节成功标准 |

### 8.4 工作量拆分

| 模块 | 预估人日 | 说明 |
| --- | --- | --- |
| 工程骨架与部署 | 5 | 仓库、Compose、配置。CI 放到 P4 |
| 认证与用户 | 6 | JWT、角色、资料、封禁 |
| 题目与用例 | 8 | 公开接口、管理端、缓存 |
| 前端主流程 | 10 | 列表、做题、提交、管理页 |
| 沙箱 | 10 | Docker 执行、多语言、限制与清理 |
| 异步判题 | 8 | 队列、状态机、比对、统计 |
| 榜单、限流、审计 | 4 | 统计与保护 |
| 测试与安全验证 | 6 | 用例、恶意样例、回归 |
| 文档与演示 | 3 | README、演示账号、录屏脚本 |
| 合计 | 60 | 对应 12 周全职 |

### 8.5 里程碑

| 里程碑 | 时间 | 可演示内容 |
| --- | --- | --- |
| M1 骨架可运行 | 第 1 周末 | Compose 启动，接口文档可打开 |
| M2 看题可登录 | 第 4 周末 | 注册登录后浏览已发布题目 |
| M3 单语言判题 | 第 6 周末 | C++ 提交后得到 AC / WA |
| M4 多语言闭环 | 第 8 周末 | 四种语言提交、查询、代码脱敏 |
| M5 功能冻结 | 第 10 周末 | 管理端、榜单、限流可用 |
| M6 验收通过 | 第 12 周末 | 按第 10 章清单验收并完成包装材料 |

---

## 9. 开发计划

### 9.1 第 1 周：工程骨架

实现级任务分解、模块包结构、配置键、Compose 片段与 P0 验收清单见 [p0-工程骨架详细开发文档.md](p0-工程骨架详细开发文档.md)。

**目标**：从 0 建立可协作、可启动的工程。

任务：

- 初始化 `oj-judge` 仓库和模块结构
- 配置 Maven 多模块、前端 Vite 工程、代码风格
- 编写 `docker-compose.yml`，拉起 MySQL、Redis、API、Worker、Sandbox 空服务
- 前端 P0 不进入 Compose，使用 `pnpm dev`；Nginx 不在 P0
- 接入 Flyway，创建空库（不建业务表）
- 接入统一响应、全局异常、OpenAPI、健康检查
- 编写 README 的本地启动章节
- CI 流水线放到 P4，P0 不实现

交付物：

- 可启动的空系统
- `/actuator/health` 与前端首页
- 初始文档目录

验收：

- 新环境按 README 可在 30 分钟内启动依赖和空服务
- Compose 中 MySQL、Redis、API、Worker、Sandbox 健康检查通过
- OpenAPI 页面可访问
- 前端开发服首页可调用 ping

### 9.2 第 2 周：认证与用户

实现级任务分解、JWT 过滤链、接口契约与第 2 周验收见 [p1-账号与题目详细开发文档.md](p1-账号与题目详细开发文档.md)。

**目标**：完成账号体系和权限底座。

任务：

- 实现注册、登录、刷新、退出、当前用户
- 密码 BCrypt，JWT 过滤链，角色鉴权
- 用户资料修改、管理员禁用用户
- 前端登录、注册、路由守卫
- 初始化管理员账号的安全方式：启动时按环境变量创建，首次登录后修改密码

交付物：

- 认证接口与页面
- 权限注解或方法级鉴权

验收：

- 未登录访问需登录接口返回 401。P1 以 `GET /api/auth/me` 验收；提交接口放到 P2
- 普通用户访问管理接口返回 403
- 禁用用户无法继续访问需登录接口

### 9.3 第 3 周：题目领域与管理端

实现细节见 [p1-账号与题目详细开发文档.md](p1-账号与题目详细开发文档.md)。

**目标**：管理员可以完整维护一道题。

任务：

- 设计并迁移 `problem`、`problem_case` 表
- 实现管理端题目 CRUD、发布、下架、用例保存
- 实现公开列表和详情，隐藏用例不出普通接口
- 管理端题目编辑页，支持 Markdown 题面

交付物：

- 题目管理接口和页面
- 至少 2 道手工录入的样例题

验收：

- 草稿题对普通用户不可见
- 发布后可在列表看到
- 普通详情接口不包含隐藏用例

### 9.4 第 4 周：做题页与前端主路径

实现细节见 [p1-账号与题目详细开发文档.md](p1-账号与题目详细开发文档.md)。P1 做题页只完成看题与编辑；真正提交放到 P2。

**目标**：用户可以在浏览器中完成看题和编辑代码。

任务：

- 题目列表筛选、分页、通过率展示
- 做题页 Markdown 渲染、样例展示、Monaco 编辑器
- 语言切换与代码本地草稿
- 个人中心基础信息

交付物：

- 用户端主页面
- 基础布局和导航

验收：

- 从列表进入详情，可切换语言并保留当前代码草稿
- 未登录点击提交会跳转登录页

### 9.5 第 5 周：沙箱最小可用

实现细节见 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md)。

**目标**：独立沙箱能安全执行 C++ 程序。

任务：

- 在 P0 的 `oj-judge-sandbox` 空服务上实现执行能力
- 实现工作目录、编译、运行、超时、清理
- 接入 Docker 限制：内存、CPU、网络、只读根文件系统
- 提供 `/internal/execute`，`/health` 接入真实 Docker 探测
- 准备运行时镜像

交付物：

- 可单独调用的沙箱服务
- C++ 执行样例

验收：

- 正确程序返回 stdout
- 死循环在限制时间内被终止
- 容器内访问外网失败

### 9.6 第 6 周：提交与异步判题

实现细节见 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md)。

**目标**：打通“提交即返回、后台出结果”。

任务：

- 实现提交落库、Redis Stream 投递。提交限流放到第 9 周
- 实现 Worker 消费、状态机、结果回写
- 实现输出比对和 verdict 生成
- 前端提交详情轮询

交付物：

- C++ 端到端判题
- 提交列表和详情

验收：

- 提交接口立即返回 `submissionId`
- 正确代码最终为 AC，错误代码最终为 WA
- 重复消费不会把已完成提交再次改乱

### 9.7 第 7 周：多语言支持

实现细节见 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md)。

**目标**：Java、Python、Go 达到与 C++ 相同的可验收状态。

任务：

- 补齐四种语言的编译运行命令
- 处理 Java 类名约定和 Go 构建缓存目录
- 为每种语言准备 AC、WA、CE、TLE 样例
- 前端语言选项与后端枚举对齐

交付物：

- 多语言沙箱与判题
- 语言级测试样例

验收：

- 四种语言都能完成一次 AC 和一次 WA
- 编译失败返回 CE，且不进入运行阶段

### 9.8 第 8 周：提交可见性与统计

实现细节见 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md)。

**目标**：提交数据可查、可统计、可脱敏。

任务：

- 提交筛选、分页
- 代码可见性控制
- 更新 `submit_count`、`accept_count`、`problem_accept`、用户统计
- 管理员查看全站提交

交付物：

- 完整提交查询能力
- 题目通过率数据来源

验收：

- 他人查看提交详情时看不到代码
- 同一用户重复 AC 不会重复增加通过题数

### 9.9 第 9 周：榜单、管理完善与限流

**目标**：补齐演示所需的外围闭环。

任务：

- 全站榜单和个人统计
- 用户管理页
- 管理审计日志
- 提交限流和基础防刷
- 题目列表缓存

交付物：

- 榜单页
- 管理端用户页
- 限流生效证明

验收：

- 榜单排序符合规则
- 超过提交频率返回 429
- 管理操作可在审计日志中查到

### 9.10 第 10 周：体验打磨与功能冻结

**目标**：把系统收成可连续演示的产品。

任务：

- 统一空状态、错误提示、加载状态
- 提交结果页展示耗时、内存、错误摘要
- 修复主路径交互问题
- 冻结第一期功能，缺陷进入清单管理

交付物：

- 功能冻结版本
- 已知问题列表

验收：

- 按演示脚本可连续完成注册、看题、提交、看结果、看榜单、后台发题
- 无阻塞级缺陷

### 9.11 第 11 周：测试、安全与稳定性

**目标**：用证据证明系统可验收。

任务：

- 补齐接口测试和判题回归
- 执行恶意样例：死循环、内存膨胀、输出洪水、读敏感路径、访问外网
- 验证 Worker 重启后的未确认消息重投
- 检查日志中的 `submissionId` 和错误栈
- 修正文档与实现不一致处

交付物：

- 测试记录
- 安全验证记录

验收：

- 第 10 章用例全部执行
- 恶意样例下 API、MySQL、Redis 保持可用

### 9.12 第 12 周：部署、文档与包装

**目标**：形成可展示的项目交付包。

任务：

- 完善 Compose 一键部署（含 Nginx 与前端构建产物）
- 补齐 CI 流水线
- 准备演示数据和演示账号
- 完成 README、接口说明、架构图
- 录制 3 到 5 分钟演示路径
- 按附录整理简历描述和面试提纲

交付物：

- 可部署版本
- 演示材料
- 简历项目描述

验收：

- 在干净环境按文档完成部署
- 成功标准全部勾选
- 简历描述与实际功能一致

### 9.13 依赖关系

```mermaid
flowchart LR
  W1[第1周骨架] --> W2[第2周认证]
  W2 --> W3[第3周题目]
  W3 --> W4[第4周做题页]
  W1 --> W5[第5周沙箱]
  W4 --> W6[第6周异步判题]
  W5 --> W6
  W6 --> W7[第7周多语言]
  W7 --> W8[第8周提交统计]
  W8 --> W9[第9周榜单限流]
  W9 --> W10[第10周冻结]
  W10 --> W11[第11周测试]
  W11 --> W12[第12周包装]
```

沙箱可与题目、前端并行。异步判题必须同时依赖提交接口和沙箱最小可用版本。

### 9.14 每周固定动作

- 周一确认本周验收标准
- 每日保持主分支可启动
- 周五按验收标准演示本周出口
- 未完成项必须写明原因和是否影响后续里程碑

---

## 10. 测试与验收

### 10.1 测试策略

| 类型 | 范围 | 工具建议 |
| --- | --- | --- |
| 单元测试 | 输出规范化、verdict 判定、权限裁剪 | JUnit 5 |
| 接口测试 | 认证、题目、提交、管理接口 | Spring Boot Test + Testcontainers |
| 沙箱测试 | 编译运行、超时、内存、隔离 | 针对真实 Docker 的集成测试 |
| 前端测试 | 路由守卫、提交轮询、关键表单 | 以手工验收为主，必要时补组件测试 |
| 回归测试 | 四种语言的 AC / WA / CE / TLE | 固定题库脚本 |

第一期不追求高覆盖率数字，优先覆盖判题正确性和权限边界。

### 10.2 功能验收清单

- [ ] 注册、登录、刷新、退出可用
- [ ] 普通用户无法进入管理接口
- [ ] 管理员可创建、发布、下架题目
- [ ] 公开详情不泄露隐藏用例
- [ ] 登录用户可提交代码并立即获得 `submissionId`
- [ ] 提交状态能从 `PENDING` 变为 `FINISHED`
- [ ] 页面能展示 AC、WA、TLE、MLE、RE、CE
- [ ] 本人能看到自己的代码，他人不能
- [ ] 榜单和个人统计正确
- [ ] 禁用用户无法提交
- [ ] 超限提交返回 429

### 10.3 判题正确性用例

至少准备以下固定题目和代码：

| 编号 | 场景 | 期望 |
| --- | --- | --- |
| JC-01 | A+B 正确 C++ 代码 | AC |
| JC-02 | A+B 错误输出 | WA |
| JC-03 | 死循环 | TLE |
| JC-04 | 持续申请内存 | MLE |
| JC-05 | 语法错误 | CE |
| JC-06 | 运行时异常退出，如 `abort()` 或未捕获异常 | RE |
| JC-07 | 无限输出 | OLE |
| JC-08 | Java / Python / Go 的正确解 | AC |
| JC-09 | 行末空格差异 | 按规范化规则判定为 AC |
| JC-10 | 沙箱停止后提交 | 最终 SE 或保持可重试，且接口不崩溃 |

### 10.4 沙箱安全用例

| 编号 | 场景 | 期望 |
| --- | --- | --- |
| SC-01 | 程序尝试访问外网 | 失败，判定为 RE 或执行失败，宿主机无异常 |
| SC-02 | 程序尝试读取 `/etc/shadow` 或宿主机路径 | 失败 |
| SC-03 | 程序尝试写根文件系统 | 失败 |
| SC-04 | 程序创建大量进程 | 被 PID 限制约束 |
| SC-05 | 程序超过输出上限 | OLE |
| SC-06 | 无内部凭证调用沙箱 | 拒绝 |

### 10.5 性能与演示验收

- 本地环境题目列表和提交接口满足第 3.3 节指标
- Worker 空闲时，单次普通提交能在可接受时间内出结果
- Compose 启动后，按演示脚本 10 分钟内完成一轮完整操作
- README 中的启动步骤与实际一致

### 10.6 演示脚本

1. 打开首页，浏览题目列表。
2. 注册并登录普通用户。
3. 打开 A+B，提交一份错误代码，看到 WA。
4. 提交正确代码，看到 AC、耗时和内存。
5. 打开提交记录，确认代码仅自己可见。
6. 打开榜单，确认统计变化。
7. 使用管理员登录，创建并发布一道新题。
8. 回到普通用户提交新题。

---

## 11. 风险与应对

| 编号 | 风险 | 影响 | 应对 |
| --- | --- | --- | --- |
| R1 | 沙箱隔离不足 | 恶意代码影响宿主机 | 默认 Docker 限制、非 root、只读根文件系统、关闭网络；沙箱不暴露公网 |
| R2 | Docker Socket 挂载权限过大 | 容器逃逸后风险升高 | 仅 Sandbox 容器挂载；演示环境不对外开放 8090；后续可升级 rootless Docker 或 go-judge |
| R3 | 判题任务堆积 | 结果延迟，演示体验下降 | 限制提交频率；Worker 可扩容；队列积压可观测 |
| R4 | 进程崩溃导致重复判题 | 统计错乱 | 状态条件更新；先回写再 ACK；已完成任务直接跳过 |
| R5 | 多语言环境不一致 | 本地通过、部署失败 | 统一运行时镜像；Compose 固定镜像版本 |
| R6 | 隐藏用例泄露 | 题目失效 | 公开接口与管理接口分离；日志不打印用例内容 |
| R7 | 范围膨胀 | 周期失控 | 第一期功能冻结；比赛、讨论区、Special Judge 放入二期 |
| R8 | 密钥进入仓库 | 安全事故 | 只提交 `.env.example`；启动时检查默认密钥 |
| R9 | 前端轮询过于频繁 | API 压力上升 | 1.5 秒间隔，终态停止，最长 60 秒 |
| R10 | Java / Go 编译缓存污染 | 判题不稳定 | 每次提交使用独立工作目录，结束后清理 |

风险责任人默认为项目开发者本人。每周五检查 R1、R3、R7 三项，因为它们最容易影响演示和验收。

---

## 12. 简历包装附录

### 12.1 简历项目描述

**oj-judge 在线判题系统**

独立设计并实现练习型在线判题平台，覆盖题目管理、在线编码、代码提交、异步判题和结果查询。后端基于 Java 21 与 Spring Boot 4，前端基于 Vue 3 与 TypeScript。提交接口先落库再写入 Redis Stream，由 Worker 异步消费；代码执行拆到独立沙箱服务，使用 Docker 限制 CPU、内存、进程数、网络和文件系统。判题模块按用例比对输出并生成 AC / WA / TLE / MLE / RE / CE 等结论，同时完成 JWT 鉴权、角色权限、提交限流和代码可见性控制。系统支持 C++、Java、Python、Go，可通过 Docker Compose 一键部署。

### 12.2 可写入简历的亮点

1. 将提交接收与判题执行拆开，使用 Redis Stream 消费组实现异步判题、失败重试和重启后重投。
2. 独立实现代码沙箱服务，统一编译运行协议，并用 Docker 做资源隔离和执行后清理。
3. 将流程状态与判题结论分离，避免“成功 / 失败”和 AC / WA 语义混淆。
4. 通过数据库条件更新保证同一提交不会被重复判题，先回写结果再确认消息。
5. 公开接口与管理接口分离，隐藏测试用例和他人代码按角色裁剪。
6. 使用模块化单体承载业务，用独立 Worker 和 Sandbox 保留扩展空间，避免过早引入完整微服务。

### 12.3 面试可展开的问题

1. 为什么提交接口必须异步，同步判题会带来什么问题。
2. Redis Stream 和进程内线程池、RabbitMQ 分别适合什么阶段。
3. 为什么沙箱要比对逻辑更靠近执行层，而期望输出留在 Worker。
4. Docker 限制了哪些资源，为什么默认关闭网络和写权限。
5. 如何避免 Worker 重复消费导致同一提交被判两次。
6. 为什么第一期不做完整微服务。
7. 输出比对为什么要做规范化，规范化过度会有什么问题。
8. 如何区分用户程序错误和平台系统错误。
9. 代码可见性和隐藏用例分别如何防止泄露。
10. 如果提交量上升，优先扩展哪一层。

### 12.4 讲述时的事实边界

简历和面试只陈述已经实现并可演示的能力。第二期规划可以作为后续演进说明，不写成已完成功能。性能数字只使用自己实测过的结果。沙箱能力按实际限制项讲述，不把 Docker 隔离表述成绝对安全。

### 12.5 建议演示材料

- 仓库 README：架构图、启动步骤、演示账号
- 3 到 5 分钟录屏：看题、WA、AC、管理端发题
- 一份判题样例说明：四种语言和主要 verdict
- 一份安全说明：沙箱限制项和内部接口保护

---

## 13. 附录

### 13.1 第一期演示数据建议

| 题号 | 标题 | 难度 | 用途 |
| --- | --- | --- | --- |
| 1001 | A+B | easy | 主演示题 |
| 1002 | 字符串反转 | easy | 字符串处理 |
| 1003 | 数组最大值 | easy | 多组输入 |
| 1004 | 括号匹配 | medium | 边界数据 |
| 1005 | 斐波那契 | medium | 时间限制 |
| 1006 | 区间和 | medium | 较大输入 |
| 1007 | 编译错误样例题 | easy | 展示 CE |
| 1008 | 输出格式敏感题 | easy | 展示规范化比对 |

### 13.2 本地开发启动顺序

1. 启动 MySQL 与 Redis。
2. 执行数据库迁移并导入演示数据。
3. 构建或拉取沙箱运行时镜像。
4. 启动 Sandbox，确认 `/health`。
5. 启动 API 与 Worker。
6. 启动前端开发服务。P0 使用 `pnpm dev`；Nginx 访问构建产物放到 P4。

### 13.3 第二期路线

1. 判题结果改为 SSE 推送，减少轮询。
2. 引入 MinIO 管理大型用例。
3. 增加比赛和封榜。
4. 评估接入 go-judge，替换自研 Docker 执行器。
5. 在 Worker 数量明显上升后，再评估是否拆分业务服务。

### 13.4 文档维护

实现过程中若接口、表结构或 verdict 规则发生变化，先改本文再改代码。里程碑验收以本文第 2.4 节、第 9 章和第 10 章为准。P0 实现细节以同目录 [p0-工程骨架详细开发文档.md](p0-工程骨架详细开发文档.md) 为准。P1 实现细节以同目录 [p1-账号与题目详细开发文档.md](p1-账号与题目详细开发文档.md) 为准。P2 实现细节以同目录 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md) 为准。智能体过程文档目录约定为 `docs/agents/p0/`、`docs/agents/p1/`、`docs/agents/p2/`。
