# COMMENT 注释中文化与作者

## 任务

按用户要求，把仓库中代码与配置注释统一为简体中文，并为源码与适合加文件头的配置文件写入作者 `jacobzp`。

明确不做：

- 不改业务逻辑、标识符、配置键、接口路径、日志关键字
- 不改 `node_modules/`、`target/`、`dist/`、锁文件、生成文件
- 不改 `AGENTS.md` 以外的无关文档正文（开发文档未要求注释语言，无需回写）
- 不提交 `.env` 或密钥

## 改动范围

后端 Java（主代码与测试）：

- `oj-judge-server/oj-judge-common/**`
- `oj-judge-server/oj-judge-api/**`
- `oj-judge-server/oj-judge-worker/**`
- `oj-judge-server/oj-judge-sandbox/**`

前端：

- `oj-judge-web/src/**`（TS / Vue / CSS / 类型声明）
- `oj-judge-web/vite.config.ts`、`eslint.config.js`、`index.html`
- `oj-judge-web/tsconfig.json`、`tsconfig.app.json`、`tsconfig.node.json`
- `oj-judge-web/pnpm-workspace.yaml`、`oj-judge-web/.gitignore`

配置与工程文件：

- 根目录 `.env.example`、`.editorconfig`、`.gitignore`、`docker-compose.yml`
- `oj-judge-server/Dockerfile` 与各模块 `pom.xml`
- `application*.yml`、`logback-spring.xml`
- `V1__baseline.sql`、`deploy/mysql/init/01-charset.sql`
- `AutoConfiguration.imports`

过程文档：

- 本文 `docs/agents/p0/COMMENT-注释中文化与作者.md`

## 处理规则

1. 现有英文或其他非中文注释改为简体中文，保留原意与有用说明。
2. Java 使用类级 Javadoc：简要中文说明 + `@author jacobzp`。原有 `@param` 一并译为中文。
3. 前端与其他源码按语言惯用注释写明作者；Vue 单文件组件使用文件头 HTML 注释。
4. 配置文件在支持注释时加中文文件头并写明作者。`package.json` 等纯 JSON 不加注释。`tsconfig*.json` 本身支持 JSONC，已加作者说明。
5. 日志关键字保持原文，包括：
   - `Worker skeleton started, judge consumer not enabled`
   - `Sandbox skeleton started, docker execution not enabled`
   - 默认密钥 / 内部令牌 WARN 文案
6. Maven `<description>` 属于 POM 元数据字段，不是注释，保持原文。
7. OpenAPI `@Tag` / `@Operation`、错误码用户可见文案、测试方法名保持原样。
8. 开发文档未规定注释语言，与本次要求无冲突，未回写基线或 P0 文档。

## 作者注释格式

| 类型 | 格式 |
| --- | --- |
| Java | `/** 中文说明。 @author jacobzp */` |
| TS / JS | 文件头 `/** 中文说明。 @author jacobzp */` |
| Vue | 文件头 `<!-- 中文说明。 @author jacobzp -->` |
| CSS | `/* 中文说明。作者：jacobzp */` |
| YAML / Dockerfile / `.env.example` / `.gitignore` / `.editorconfig` | `# ... 作者：jacobzp` |
| XML / POM / logback | `<!-- ... 作者：jacobzp -->` |
| SQL | `-- ... 作者：jacobzp` |

## 结果

- 仓库内可改注释已中文化，源码与适合加头的配置已标注作者 `jacobzp`。
- 后端：`mvn -f oj-judge-server/pom.xml spotless:apply test` 通过；`spotless:check` 通过。
- 前端：Node `v26.15.1`、pnpm `12.31.0` 下 `pnpm lint`、`pnpm build` 通过。
- 开发文档无需因注释语言冲突而修订。

## 自测

环境：Windows 11，JDK 21.0.10，Maven 3.9.11，Node 26.15.1，pnpm 12.31.0。

```text
mvn -f oj-judge-server/pom.xml spotless:apply test
# BUILD SUCCESS
# common 4、api 2、sandbox 1，失败 0

mvn -f oj-judge-server/pom.xml spotless:check
# BUILD SUCCESS

# Node 26.15.1
pnpm lint
# 退出码 0

pnpm build
# vue-tsc 与 vite build 成功
```

## 遗留问题

- 日志与验收关键字仍为英文，按任务要求保留。
- POM `<description>` 仍为英文元数据，未当作注释改写。
- `package.json` 为纯 JSON，不能加作者注释。
- `.gitkeep` 空占位文件未加注释。
- Worker 模块目前没有测试类，仅有 `.gitkeep`。

## 下游接口

后续新增 Java / 前端 / 配置文件时，沿用本文作者格式与中文注释约定。验收仍依赖既有英文启动日志关键字。
