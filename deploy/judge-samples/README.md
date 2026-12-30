# 判题样例与回归脚本

本目录提供四种语言的固定判题样例，以及只依赖 Python 标准库的回归脚本 `run_samples.py`。基准题为已发布的 **A+B**（`2137876963605037058`），时间限制 1000ms，内存限制 256MB。用例为：

| seq | 输入 | 期望输出 |
| --- | --- | --- |
| 1 | `1 2\n` | `3\n` |
| 2 | `100 200\n` | `300\n` |

另一道已发布题 **字符串反转**（`2137876963948969985`）限制相同，但本目录样例按 A+B 编写，不能直接拿来对该题做 AC / WA 回归。

Java 样例的类名必须为 `Main`。`java/ce_class.java` 故意使用其他类名，期望 CE。

## 覆盖范围

| 语言 | 样例 |
| --- | --- |
| cpp / java / python / go | AC、WA、CE、TLE、MLE、RE |
| cpp | 另含 OLE、行末空格（期望 AC）、sleep 超时、访问外网、读 `/etc/shadow`、进程数超限 |
| java | 另含类名不是 `Main` 的 CE |

访问外网、读敏感文件、进程数超限在隔离生效时以非 0 退出，期望 RE。直连沙箱时脚本会按与 Worker 相同的规则规范化输出，从而得到 AC / WA。

## 运行

在仓库根目录执行。凭证只从环境变量或命令行参数读取，不要把真实口令写进脚本或提交记录。

离线检查清单和脚本自身：

```text
python deploy/judge-samples/run_samples.py --check
```

直连沙箱：

```text
$env:OJ_SANDBOX_URL='http://127.0.0.1:8090'
$env:INTERNAL_TOKEN='<与沙箱一致的内部凭证>'
python deploy/judge-samples/run_samples.py --mode sandbox
```

登录 API 走完整链路（会真实提交，影响统计，仅在整套判题链路就绪后使用）：

```text
$env:OJ_API_URL='http://127.0.0.1:8080'
$env:OJ_USERNAME='<用户名>'
$env:OJ_PASSWORD='<密码>'
$env:OJ_PROBLEM_ID='2137876963605037058'
python deploy/judge-samples/run_samples.py --mode api
```

也可用参数覆盖：`--sandbox-url`、`--internal-token`、`--api-url`、`--username`、`--password`、`--problem-id`、`--sample <id>`。

沙箱 HTTP 超时默认 200 秒，大于沙箱总时限 180 秒。API 模式默认每条提交最多等待 240 秒。

## 注意

- 沙箱模式不访问 MySQL / Redis，也不会入队。
- API 模式会向共享队列提交，不要在并行开发期间对共用环境批量执行。
- `INTERNAL_TOKEN`、用户名和密码不要写进本目录文件。
