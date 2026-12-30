# oj-judge-web

前端工程：Vite + Vue 3 + TypeScript。开发时默认把 `/api` 代理到 `http://localhost:8080`。

P2 已实现登录、注册、个人中心、无权限页、题目列表、做题页、真实提交、提交详情轮询、我的提交和管理端发题 / 提交管理。

推荐 Node 26，最低 Node 22；包管理器为 pnpm。本机 PATH 若没有 `pnpm`，可用 `npx pnpm@12.31.0`。

```bash
pnpm install
pnpm dev
```

页面：

- `/problems`、`/problems/:id`：看题、草稿、提交
- `/submissions`、`/submissions/:id`：本人提交与详情轮询
- `/admin/problems`、`/admin/submissions`：管理端题目与全站提交

完整启动说明见仓库根目录 [README.md](../README.md)。
