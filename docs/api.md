# API

随 OpenAPI 生成。P0 完成后以运行中的接口文档为准。P1 账号与题目的接口契约见 [p1-账号与题目详细开发文档.md](p1-账号与题目详细开发文档.md)；这些业务接口尚未实现，下文仍只记录当前可调用的探测接口。

- OpenAPI JSON：`http://localhost:8080/v3/api-docs`
- Swagger UI：`http://localhost:8080/swagger-ui.html`

本文档记录 P0 需要的探测接口，不替代 OpenAPI。后续阶段按实际业务接口补全。

统一业务响应信封：

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

`code === 0` 表示成功。Sandbox 的 `GET /health` 不使用该信封。

## P0 探测接口

### GET /api/ping

健康探测用 Ping。P0 无需鉴权。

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

API 聚合健康。P0 使用 `management.endpoint.health.show-details=always`，未授权访问也能看到组件细节。

期望：HTTP 200，`"status":"UP"`，且存在 `components.db`、`components.redis`。MySQL 或 Redis 不可用时对应组件为 DOWN。

Worker 使用同一路径，端口 8081：`http://localhost:8081/actuator/health`。

### GET /health（Sandbox）

宿主机验收：`http://localhost:8090/health`。Compose 网络内：`http://sandbox:8090/health`。

期望：HTTP 200，根 JSON，不包在 `Result` 信封内：

```json
{
  "status": "UP",
  "service": "oj-judge-sandbox",
  "docker": "NOT_CHECKED"
}
```

P0 不实现 `POST /internal/execute`，也不探测 Docker Engine。

## 文档入口

浏览器打开 Swagger UI 后应能看到 `ping` 接口。`/swagger-ui.html` 会跳转到 `/swagger-ui/index.html`。
