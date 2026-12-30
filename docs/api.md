# API

随 OpenAPI 生成。P2 完成后以运行中的接口文档为准。账号与题目契约同时见 [p1-账号与题目详细开发文档.md](p1-账号与题目详细开发文档.md)。提交与沙箱契约见 [p2-沙箱与判题详细开发文档.md](p2-沙箱与判题详细开发文档.md)。

- OpenAPI JSON：`http://localhost:8080/v3/api-docs`
- Swagger UI：`http://localhost:8080/swagger-ui.html`

本文档记录当前可调用接口，不替代 OpenAPI。

统一业务响应信封：

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

`code === 0` 表示成功。Sandbox 的 `GET /health` 与成功的 `POST /internal/execute` 不使用该信封。

## 鉴权与配置

- 需登录接口携带请求头：`Authorization: Bearer <accessToken>`
- access token 有效期 1800 秒；refresh token 用于 `POST /api/auth/refresh`
- `JWT_SECRET` 的 UTF-8 长度至少 32 字节，否则 API 拒绝启动
- 开发管理员缺省 `admin` / `admin_change_me`。该口令仅用于开发，登录后必须修改
- 启动时若管理员用户名不存在则创建；已存在则不覆盖密码
- 雪花 ID 超出 JavaScript 安全整数。响应 JSON 中的用户 ID、题目 ID、提交 ID、`createdBy` 以字符串返回
- Worker 调用 Sandbox 时携带 `X-Internal-Token`。缺失或不匹配返回 401 / `40100`

错误码（P2 会触发）：

| code | HTTP | 典型场景 |
| --- | --- | --- |
| 0 | 200 | 成功 |
| 40000 | 400 | 参数校验失败、发布时无用例、禁用自己、代码为空或超长、语言不支持、筛选参数非法、用例过大 |
| 40100 | 401 | 未登录、access / refresh 无效；沙箱内部凭证无效 |
| 40101 | 401 | 登录失败，文案「用户名或密码错误」 |
| 40300 | 403 | 已登录但不是管理员 |
| 40301 | 403 | 账号已禁用 |
| 40400 | 404 | 用户或已发布题目不存在；未发布题对普通用户也用该码；提交不存在或不可见 |
| 40900 | 409 | 用户名已存在 |
| 50000 | 500 | 未处理异常 |
| 50010 | 503 | 沙箱暂不可用，仅出现在内部接口 |

P2 不实现提交限流，`42900` 不会触发。

## 探测与健康

### GET /api/ping

健康探测用 Ping。无需鉴权。

成功示例：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "service": "oj-judge-api",
    "profile": "api",
    "time": "2026-12-29T11:06:35+08:00"
  }
}
```

| 字段 | 说明 |
| --- | --- |
| `data.service` | 固定 `oj-judge-api` |
| `data.profile` | 当前 active profile |
| `data.time` | ISO-8601 服务器时间 |

响应头包含 `X-Trace-Id`。请求若已带非空 `X-Trace-Id`，服务端原样回写。

### GET /actuator/health

API 聚合健康。使用 `management.endpoint.health.show-details=always`，未授权访问也能看到组件细节。

期望：HTTP 200，`"status":"UP"`，且存在 `components.db`、`components.redis`。MySQL 或 Redis 不可用时对应组件为 DOWN。

Worker 使用同一路径，端口 8081：`http://localhost:8081/actuator/health`。

### GET /health（Sandbox）

宿主机验收：`http://localhost:8090/health`。Compose 网络内：`http://sandbox:8090/health`。宿主机映射只绑定 `127.0.0.1`。

期望：HTTP 200，根 JSON，不包在 `Result` 信封内：

```json
{
  "status": "UP",
  "service": "oj-judge-sandbox",
  "docker": "UP"
}
```

`status` 表示进程存活，固定 `UP`。`docker` 为 `UP`、`IMAGE_MISSING` 或 `DOWN`。

### POST /internal/execute（Sandbox）

仅供 Worker 调用。请求头：`X-Internal-Token`、可选 `X-Trace-Id`。

成功时 HTTP 200，根 JSON 含 `compile` 与 `results`。失败时走 `Result` 信封：400 / 401 / 503 / 500。Worker 以 HTTP 状态码区分成功与失败。

## 认证

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 否 | 注册。成功不自动登录 |
| POST | `/api/auth/login` | 否 | 登录，返回 `accessToken`、`refreshToken`、`expiresIn=1800`、`user` |
| POST | `/api/auth/refresh` | 否 | 刷新。成功后旧 refresh token 立即失效 |
| POST | `/api/auth/logout` | 是 | 退出。请求体带当前 `refreshToken`，幂等 |
| GET | `/api/auth/me` | 是 | 当前用户。未登录返回 401 / `40100` |

注册请求：`username`、`password`，可选 `nickname`。用户名 4 到 32 位，仅字母数字下划线；密码 8 到 32 位。

登录失败统一 401 / `40101`。用户名冲突 409 / `40900`。禁用账号登录或刷新返回 403 / `40301`。

## 用户

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/users/{id}/profile` | 否 | 公开资料，不含角色和状态 |
| PATCH | `/api/users/me` | 是 | 修改昵称、简介。请求中出现 `username` 返回 `40000` |
| POST | `/api/users/me/password` | 是 | 修改密码。旧密码错误返回 `40000`，「原密码不正确」 |
| GET | `/api/admin/users` | 管理员 | 用户分页 |
| PATCH | `/api/admin/users/{id}/status` | 管理员 | 启用或禁用。不能禁用自己 |

禁用后，该用户现有 access token 再访问需登录接口返回 403 / `40301`。

用户资料中的 `solvedCount`、`submitCount` 为真实统计。只统计进入 `FINISHED` 的提交；`FAILED` / `SE` 不计入。

## 公开题目

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/problems` | 否 | 已发布题目分页。查询参数：`page`、`pageSize`、`keyword`、`tag`、`difficulty` |
| GET | `/api/problems/{id}` | 否 | 已发布题目详情 |

公开列表只返回 `published`。草稿、下架、不存在或已删除的详情一律 404 / `40400`。

公开详情包含题面、输入输出说明、样例、时限、内存和语言。不含 `answerMd`、`status`、`createdBy` 和隐藏用例。`acceptRate` 为 0 到 1 的真实通过率，例如 `0.3333`。

## 提交

均需登录。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/submissions` | 提交代码。成功立即返回字符串 `submissionId` 与 `PENDING` |
| GET | `/api/submissions` | 我的提交。管理员调用时也只返回本人记录 |
| GET | `/api/submissions/{id}` | 提交详情，按 `access` 裁剪字段 |

创建请求：

```json
{
  "problemId": "2137876963605037058",
  "language": "cpp",
  "code": "#include <cstdio>\nint main(){int a,b;scanf(\"%d%d\",&a,&b);printf(\"%d\\n\",a+b);return 0;}"
}
```

`problemId` 以字符串接收，也兼容数字。`language` 为 `cpp` / `java` / `python` / `go`。`code` 非空白且 UTF-8 不超过 65536 字节。未登录 401；题目未发布或不存在 404；语言不被题目支持 400。

成功 `data`：

```json
{ "submissionId": "3001", "status": "PENDING" }
```

我的提交查询参数：`page`、`pageSize`、`problemId`、`status`、`language`、`verdict`。排序为 `created_at DESC, id DESC`。列表项含 `id`、`problemId`、`problemTitle`、`language`、`status`、`verdict`、`timeUsedMs`、`memoryUsedKb`、`createdAt`。

详情 `access` 为 `PUBLIC`、`OWNER`、`ADMIN`。管理员查看自己的提交时也是 `ADMIN`。不可见字段从 JSON 中省略：

| 字段 | 他人 | 本人 | 管理员 |
| --- | --- | --- | --- |
| `code`、`message`、`compileMessage` | 不可见 | 可见 | 可见 |
| `failedCaseSeq`、`retryCount`、`judgeInfo` | 不可见 | 不可见 | 可见 |

`judgeInfo` 只含限制、编译信息和各用例结论，不含用例输入输出和程序输出。题目已下架或删除时，他人访问返回 404，本人和管理员仍可访问。

## 管理端题目

均需管理员。普通用户返回 403 / `40300`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/admin/problems` | 管理端分页，可按 `status`、`keyword`、`difficulty` 筛选 |
| GET | `/api/admin/problems/{id}` | 完整题面、参考说明与全部用例 |
| POST | `/api/admin/problems` | 创建草稿，成功 `data.id` 为字符串 |
| PUT | `/api/admin/problems/{id}` | 更新题面与配置，不能直接改 `status` |
| PUT | `/api/admin/problems/{id}/cases` | 覆盖保存用例。`sample` 为布尔值。单条输入或输出不超过 8MB，全部用例输入与输出合计不超过 32MB |
| POST | `/api/admin/problems/{id}/publish` | 发布。至少 1 组用例，否则 `40000` |
| POST | `/api/admin/problems/{id}/archive` | 下架。仅已发布题目可下架 |
| DELETE | `/api/admin/problems/{id}` | 逻辑删除 |

修改题目不会覆盖 `submitCount`、`acceptCount`。

## 管理端提交

| 方法 | 路径 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/admin/submissions` | 管理员 | 全站提交分页 |

在我的提交筛选条件上增加 `userId` 和 `username`（精确匹配）。列表项额外包含 `userId`、`username`、`nickname`、`failedCaseSeq`、`retryCount`、`judgedAt`。详情复用 `GET /api/submissions/{id}`。

## 文档入口

浏览器打开 Swagger UI 后应能看到 ping、auth、problem、admin、Submission、Admin Submission 分组。`/swagger-ui.html` 会跳转到 `/swagger-ui/index.html`。health、Swagger、`GET /api/ping` 无需登录。
