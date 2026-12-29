# oj-judge-web

前端工程：Vite + Vue 3 + TypeScript。开发时默认把 `/api` 代理到 `http://localhost:8080`。

P1 已实现登录、注册、个人中心、无权限页、题目列表、做题页和管理端发题。做题页提交按钮在 P1 只做登录跳转和 P2 提示，不调用提交接口。

推荐 Node 26，最低 Node 22；包管理器为 pnpm。

```bash
pnpm install
pnpm dev
```

完整启动说明见仓库根目录 [README.md](../README.md)。
