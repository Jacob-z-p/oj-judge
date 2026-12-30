#!/usr/bin/env python3
# 判题样例回归脚本。只用 Python 标准库，可在 Windows 宿主机直接运行。
# 作者：jacobzp

from __future__ import annotations

import argparse
import json
import os
import sys
import time
import uuid
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any


ROOT = Path(__file__).resolve().parent
DEFAULT_CASES = ROOT / "cases.json"
TERMINAL_STATUSES = {"FINISHED", "FAILED"}
OUTPUT_LIMIT_DEFAULT = 16 * 1024 * 1024
OUTPUT_LIMIT_MIN_FOR_JUDGE = 1024 * 1024


def output_limit_for(expected_output: str | None) -> int:
    expected_bytes = 0 if expected_output is None else len(expected_output.encode("utf-8"))
    doubled = 2 * expected_bytes
    at_least_one_mb = max(OUTPUT_LIMIT_MIN_FOR_JUDGE, doubled)
    return min(OUTPUT_LIMIT_DEFAULT, at_least_one_mb)


def normalize_output(text: str | None) -> str:
    if text is None or text == "":
        return ""
    unified = text.replace("\r\n", "\n")
    lines = unified.split("\n")
    stripped = [line.rstrip(" \t") for line in lines]
    last_content = -1
    for index, line in enumerate(stripped):
        if line != "":
            last_content = index
    if last_content < 0:
        return ""
    return "\n".join(stripped[: last_content + 1])


def load_manifest(path: Path) -> dict[str, Any]:
    with path.open("r", encoding="utf-8") as handle:
        data = json.load(handle)
    if not isinstance(data, dict):
        raise ValueError("cases.json 根节点必须是对象")
    return data


def read_code(relative: str) -> str:
    path = ROOT / relative
    return path.read_text(encoding="utf-8")


def env_or_arg(cli_value: str | None, env_name: str, default: str | None = None) -> str | None:
    if cli_value is not None and cli_value != "":
        return cli_value
    env_value = os.environ.get(env_name)
    if env_value is not None and env_value != "":
        return env_value
    return default


def require_value(value: str | None, label: str) -> str:
    if value is None or value.strip() == "":
        raise SystemExit(f"缺少 {label}。请通过命令行参数或环境变量提供，不要把真实密钥写进仓库。")
    return value


def http_json(
    method: str,
    url: str,
    *,
    headers: dict[str, str] | None = None,
    payload: dict[str, Any] | None = None,
    timeout: float = 30.0,
) -> tuple[int, Any, str]:
    body = None if payload is None else json.dumps(payload, ensure_ascii=False).encode("utf-8")
    request_headers = {"Accept": "application/json"}
    if headers:
        request_headers.update(headers)
    if body is not None:
        request_headers["Content-Type"] = "application/json; charset=utf-8"
    request = urllib.request.Request(url, data=body, headers=request_headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            raw = response.read().decode("utf-8", errors="replace")
            parsed: Any
            try:
                parsed = json.loads(raw) if raw else None
            except json.JSONDecodeError:
                parsed = None
            return response.status, parsed, raw
    except urllib.error.HTTPError as error:
        raw = error.read().decode("utf-8", errors="replace")
        try:
            parsed = json.loads(raw) if raw else None
        except json.JSONDecodeError:
            parsed = None
        return error.code, parsed, raw


def join_url(base: str, path: str) -> str:
    return base.rstrip("/") + path


def check_manifest(manifest: dict[str, Any]) -> list[str]:
    errors: list[str] = []
    required_by_language = {
        "cpp": {"AC", "WA", "CE", "TLE", "MLE", "RE", "OLE"},
        "java": {"AC", "WA", "CE", "TLE", "MLE", "RE"},
        "python": {"AC", "WA", "CE", "TLE", "MLE", "RE"},
        "go": {"AC", "WA", "CE", "TLE", "MLE", "RE"},
    }
    extra_cpp_ids = {
        "cpp-ole",
        "cpp-trailing-space",
        "cpp-sleep",
        "cpp-network",
        "cpp-shadow",
        "cpp-pids",
    }
    samples = manifest.get("samples")
    cases = manifest.get("cases")
    if not isinstance(samples, list) or not samples:
        return ["cases.json 缺少 samples"]
    if not isinstance(cases, list) or not cases:
        errors.append("cases.json 缺少 cases")
    else:
        seqs = [item.get("seq") for item in cases if isinstance(item, dict)]
        if seqs != list(range(1, len(cases) + 1)):
            errors.append("用例 seq 必须从 1 起严格递增")
        for item in cases:
            if not isinstance(item, dict) or "input" not in item or "output" not in item:
                errors.append("用例必须包含 input 与 output")
                break

    seen_ids: set[str] = set()
    verdicts_by_language: dict[str, set[str]] = {key: set() for key in required_by_language}
    sample_ids: set[str] = set()
    java_main_ok = False
    java_wrong_class = False

    for sample in samples:
        if not isinstance(sample, dict):
            errors.append("sample 必须是对象")
            continue
        sample_id = str(sample.get("id") or "")
        language = str(sample.get("language") or "")
        relative = str(sample.get("file") or "")
        verdict = str(sample.get("apiVerdict") or "")
        sandbox = sample.get("sandbox")
        if not sample_id or sample_id in seen_ids:
            errors.append(f"样例 id 缺失或重复: {sample_id}")
        seen_ids.add(sample_id)
        sample_ids.add(sample_id)
        if language not in required_by_language:
            errors.append(f"{sample_id} 语言非法: {language}")
        if verdict not in {"AC", "WA", "TLE", "MLE", "RE", "CE", "OLE", "SE"}:
            errors.append(f"{sample_id} 结论非法: {verdict}")
        if language in verdicts_by_language:
            verdicts_by_language[language].add(verdict)
        path = ROOT / relative
        if not relative or not path.is_file():
            errors.append(f"{sample_id} 找不到源文件: {relative}")
            continue
        code = path.read_text(encoding="utf-8")
        if not code.strip():
            errors.append(f"{sample_id} 源文件为空")
        if language == "java":
            if sample_id == "java-ce-class":
                java_wrong_class = "class Main" not in code
            elif "class Main" in code:
                java_main_ok = True
            else:
                errors.append(f"{sample_id} 的 Java 类名必须为 Main")
        if not isinstance(sandbox, dict) or "compileSuccess" not in sandbox:
            errors.append(f"{sample_id} 缺少 sandbox.compileSuccess")

    for language, required in required_by_language.items():
        missing = sorted(required - verdicts_by_language[language])
        if missing:
            errors.append(f"{language} 缺少结论: {', '.join(missing)}")
    missing_cpp = sorted(extra_cpp_ids - sample_ids)
    if missing_cpp:
        errors.append("cpp 缺少附加样例: " + ", ".join(missing_cpp))
    if "java-ce-class" not in sample_ids:
        errors.append("缺少 Java 非 Main 类名样例")
    if not java_main_ok:
        errors.append("Java 正常样例必须声明 class Main")
    if not java_wrong_class:
        errors.append("java-ce-class 不应声明 class Main")

    if normalize_output("3   \n") != "3":
        errors.append("输出规范化未去掉行末空格")
    if normalize_output("3\r\n\r\n") != "3":
        errors.append("输出规范化未处理 CRLF 与末尾空行")
    if output_limit_for("3\n") != OUTPUT_LIMIT_MIN_FOR_JUDGE:
        errors.append("短期望输出的 outputLimitBytes 应为 1MB")
    return errors


def derive_sandbox_verdict(manifest: dict[str, Any], response: dict[str, Any]) -> str:
    compile_info = response.get("compile") or {}
    results = response.get("results") or []
    if compile_info.get("success") is False:
        return "CE"
    expected_outputs = [str(item.get("output") or "") for item in manifest["cases"]]
    if not results:
        return "SE"
    for index, result in enumerate(results):
        status = str(result.get("status") or "")
        if status != "OK":
            return status
        actual = normalize_output(result.get("stdout"))
        expected = normalize_output(expected_outputs[index] if index < len(expected_outputs) else "")
        if actual != expected:
            return "WA"
    if len(results) != len(expected_outputs):
        return "SE"
    return "AC"


def check_sandbox_shape(sample: dict[str, Any], response: dict[str, Any]) -> list[str]:
    errors: list[str] = []
    expected = sample.get("sandbox") or {}
    compile_info = response.get("compile") or {}
    results = response.get("results")
    if not isinstance(results, list):
        return ["响应缺少 results 数组"]
    success = bool(compile_info.get("success"))
    if success != bool(expected.get("compileSuccess")):
        errors.append(
            f"compile.success 期望 {expected.get('compileSuccess')}，实际 {compile_info.get('success')}"
        )
    if expected.get("resultsEmpty") and results:
        errors.append("编译失败时 results 应为空数组")
    contains = expected.get("compileMessageContains")
    if contains and contains not in str(compile_info.get("message") or ""):
        errors.append(f"compile.message 应包含 {contains}")
    statuses = expected.get("caseStatuses")
    if isinstance(statuses, list):
        actual_statuses = [str(item.get("status") or "") for item in results]
        if actual_statuses[: len(statuses)] != statuses:
            errors.append(f"用例状态期望 {statuses}，实际 {actual_statuses}")
        elif success and statuses and statuses[-1] != "OK" and len(actual_statuses) != len(statuses):
            errors.append("遇到首个非 OK 后应停止，results 应为前缀")
        elif success and statuses and statuses[-1] == "OK" and actual_statuses != statuses:
            errors.append(f"全部通过时期望状态 {statuses}，实际 {actual_statuses}")
    return errors


def run_check(manifest: dict[str, Any]) -> int:
    errors = check_manifest(manifest)
    if errors:
        print("离线检查失败:")
        for item in errors:
            print(f"  - {item}")
        return 1
    print(f"离线检查通过: {len(manifest['samples'])} 个样例，{len(manifest['cases'])} 组 A+B 用例")
    return 0


def sandbox_headers(token: str) -> dict[str, str]:
    return {
        "X-Internal-Token": token,
        "X-Trace-Id": uuid.uuid4().hex,
    }


def preflight_sandbox(base_url: str, token: str, timeout: float) -> list[str]:
    errors: list[str] = []
    status, body, raw = http_json("GET", join_url(base_url, "/health"), timeout=timeout)
    if status != 200 or not isinstance(body, dict):
        errors.append(f"/health 失败: HTTP {status}")
        return errors
    docker_status = body.get("docker")
    print(f"沙箱健康检查: status={body.get('status')} docker={docker_status}")
    if docker_status != "UP":
        errors.append(f"沙箱 docker 状态不是 UP: {docker_status}")

    probe = {
        "submissionId": "1",
        "language": "cpp",
        "code": "int main(){return 0;}",
        "timeLimitMs": 1000,
        "memoryLimitKb": 262144,
        "cases": [{"seq": 1, "input": "", "outputLimitBytes": 1048576}],
    }
    missing_status, missing_body, _ = http_json(
        "POST",
        join_url(base_url, "/internal/execute"),
        payload=probe,
        timeout=timeout,
    )
    if missing_status != 401:
        errors.append(f"缺少内部凭证时期望 401，实际 {missing_status}")
    elif isinstance(missing_body, dict) and missing_body.get("code") not in (40100, None):
        errors.append(f"缺少内部凭证时期望 code=40100，实际 {missing_body.get('code')}")

    wrong_status, _, _ = http_json(
        "POST",
        join_url(base_url, "/internal/execute"),
        headers={"X-Internal-Token": "invalid-token", "X-Trace-Id": uuid.uuid4().hex},
        payload=probe,
        timeout=timeout,
    )
    if wrong_status != 401:
        errors.append(f"错误内部凭证时期望 401，实际 {wrong_status}")
    if not token:
        errors.append("内部凭证为空")
    return errors


def execute_sandbox_sample(
    base_url: str,
    token: str,
    manifest: dict[str, Any],
    sample: dict[str, Any],
    timeout: float,
    submission_seq: int,
) -> tuple[bool, str]:
    cases = []
    for item in manifest["cases"]:
        cases.append(
            {
                "seq": item["seq"],
                "input": item["input"],
                "outputLimitBytes": output_limit_for(item.get("output")),
            }
        )
    payload = {
        "submissionId": str(900000 + submission_seq),
        "language": sample["language"],
        "code": read_code(sample["file"]),
        "timeLimitMs": manifest["timeLimitMs"],
        "memoryLimitKb": manifest["memoryLimitKb"],
        "cases": cases,
    }
    status, body, raw = http_json(
        "POST",
        join_url(base_url, "/internal/execute"),
        headers=sandbox_headers(token),
        payload=payload,
        timeout=timeout,
    )
    if status != 200 or not isinstance(body, dict):
        snippet = raw.replace("\n", " ")[:180]
        return False, f"HTTP {status} {snippet}"
    shape_errors = check_sandbox_shape(sample, body)
    derived = derive_sandbox_verdict(manifest, body)
    expected = sample["apiVerdict"]
    details = [f"derived={derived}"]
    compile_info = body.get("compile") or {}
    if compile_info.get("success") is False:
        details.append("compile=fail")
    else:
        statuses = [str(item.get("status")) for item in body.get("results") or []]
        details.append("status=" + ",".join(statuses))
    if derived != expected:
        shape_errors.append(f"结论期望 {expected}，实际 {derived}")
    if shape_errors:
        return False, "; ".join(shape_errors + details)
    return True, "; ".join(details)


def login(api_url: str, username: str, password: str, timeout: float) -> str:
    status, body, raw = http_json(
        "POST",
        join_url(api_url, "/api/auth/login"),
        payload={"username": username, "password": password},
        timeout=timeout,
    )
    if status != 200 or not isinstance(body, dict) or body.get("code") != 0:
        raise SystemExit(f"登录失败: HTTP {status}")
    data = body.get("data") or {}
    token = data.get("accessToken")
    if not token:
        raise SystemExit("登录响应缺少 accessToken")
    return str(token)


def submit_and_wait(
    api_url: str,
    access_token: str,
    problem_id: str,
    sample: dict[str, Any],
    timeout: float,
    poll_interval: float,
    poll_timeout: float,
) -> tuple[bool, str]:
    headers = {"Authorization": f"Bearer {access_token}"}
    status, body, _ = http_json(
        "POST",
        join_url(api_url, "/api/submissions"),
        headers=headers,
        payload={
            "problemId": problem_id,
            "language": sample["language"],
            "code": read_code(sample["file"]),
        },
        timeout=timeout,
    )
    if status != 200 or not isinstance(body, dict) or body.get("code") != 0:
        return False, f"提交失败 HTTP {status} code={None if not isinstance(body, dict) else body.get('code')}"
    data = body.get("data") or {}
    submission_id = data.get("submissionId")
    if not submission_id:
        return False, "提交响应缺少 submissionId"
    if data.get("status") != "PENDING":
        return False, f"提交后状态期望 PENDING，实际 {data.get('status')}"

    deadline = time.time() + poll_timeout
    last_status = "PENDING"
    last_verdict = None
    while time.time() < deadline:
        detail_status, detail_body, _ = http_json(
            "GET",
            join_url(api_url, f"/api/submissions/{submission_id}"),
            headers=headers,
            timeout=timeout,
        )
        if detail_status != 200 or not isinstance(detail_body, dict) or detail_body.get("code") != 0:
            return False, f"查询详情失败 HTTP {detail_status}"
        detail = detail_body.get("data") or {}
        last_status = str(detail.get("status") or "")
        last_verdict = detail.get("verdict")
        if last_status in TERMINAL_STATUSES:
            expected = sample["apiVerdict"]
            actual = "SE" if last_status == "FAILED" else str(last_verdict or "")
            if actual != expected:
                return False, f"submissionId={submission_id} 期望 {expected}，实际 {last_status}/{actual}"
            return True, f"submissionId={submission_id} {last_status}/{actual}"
        time.sleep(poll_interval)
    return False, f"submissionId={submission_id} 轮询超时，最后状态 {last_status}/{last_verdict}"


def selected_samples(manifest: dict[str, Any], sample_id: str | None) -> list[dict[str, Any]]:
    samples = list(manifest["samples"])
    if not sample_id:
        return samples
    matched = [item for item in samples if item.get("id") == sample_id]
    if not matched:
        raise SystemExit(f"找不到样例 {sample_id}")
    return matched


def run_sandbox(args: argparse.Namespace, manifest: dict[str, Any]) -> int:
    base_url = require_value(
        env_or_arg(args.sandbox_url, "OJ_SANDBOX_URL", "http://127.0.0.1:8090"),
        "沙箱地址",
    )
    token = require_value(env_or_arg(args.internal_token, "INTERNAL_TOKEN"), "INTERNAL_TOKEN")
    timeout = args.timeout
    failures = preflight_sandbox(base_url, token, min(timeout, 15.0))
    if failures:
        print("沙箱预检失败:")
        for item in failures:
            print(f"  - {item}")
        return 1

    samples = selected_samples(manifest, args.sample)
    failed = 0
    for index, sample in enumerate(samples, start=1):
        ok, detail = execute_sandbox_sample(base_url, token, manifest, sample, timeout, index)
        mark = "PASS" if ok else "FAIL"
        print(f"[{mark}] {sample['id']} {detail}")
        if not ok:
            failed += 1
    print(f"沙箱模式完成: {len(samples) - failed}/{len(samples)} 通过")
    return 1 if failed else 0


def run_api(args: argparse.Namespace, manifest: dict[str, Any]) -> int:
    api_url = require_value(
        env_or_arg(args.api_url, "OJ_API_URL", "http://127.0.0.1:8080"),
        "API 地址",
    )
    username = require_value(env_or_arg(args.username, "OJ_USERNAME"), "OJ_USERNAME")
    password = require_value(env_or_arg(args.password, "OJ_PASSWORD"), "OJ_PASSWORD")
    problem_id = env_or_arg(args.problem_id, "OJ_PROBLEM_ID", str(manifest["problemId"]))
    problem_id = require_value(problem_id, "OJ_PROBLEM_ID")
    access_token = login(api_url, username, password, min(args.timeout, 30.0))
    samples = selected_samples(manifest, args.sample)
    failed = 0
    for sample in samples:
        ok, detail = submit_and_wait(
            api_url,
            access_token,
            problem_id,
            sample,
            min(args.timeout, 30.0),
            args.poll_interval,
            args.poll_timeout,
        )
        mark = "PASS" if ok else "FAIL"
        print(f"[{mark}] {sample['id']} {detail}")
        if not ok:
            failed += 1
    print(f"API 模式完成: {len(samples) - failed}/{len(samples)} 通过")
    return 1 if failed else 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="运行 oj-judge 判题样例回归")
    parser.add_argument("--mode", choices=("sandbox", "api"), help="sandbox 直连沙箱，api 走完整提交链路")
    parser.add_argument("--check", action="store_true", help="只做离线清单与脚本自检，不访问服务")
    parser.add_argument("--cases", default=str(DEFAULT_CASES), help="cases.json 路径")
    parser.add_argument("--sample", help="只运行指定样例 id")
    parser.add_argument("--sandbox-url", help="覆盖 OJ_SANDBOX_URL")
    parser.add_argument("--internal-token", help="覆盖 INTERNAL_TOKEN")
    parser.add_argument("--api-url", help="覆盖 OJ_API_URL")
    parser.add_argument("--username", help="覆盖 OJ_USERNAME")
    parser.add_argument("--password", help="覆盖 OJ_PASSWORD")
    parser.add_argument("--problem-id", help="覆盖 OJ_PROBLEM_ID，默认使用 cases.json 中的 A+B")
    parser.add_argument("--timeout", type=float, default=200.0, help="沙箱 HTTP 超时秒数，默认 200")
    parser.add_argument("--poll-interval", type=float, default=1.0, help="API 模式轮询间隔秒数")
    parser.add_argument("--poll-timeout", type=float, default=240.0, help="API 模式单条提交最长等待秒数")
    return parser


def main(argv: list[str] | None = None) -> int:
    parser = build_parser()
    args = parser.parse_args(argv)
    manifest = load_manifest(Path(args.cases))
    if args.check or args.mode is None:
        check_code = run_check(manifest)
        if args.mode is None:
            if not args.check:
                parser.print_help()
                return 2 if check_code == 0 else check_code
            return check_code
        if check_code != 0:
            return check_code
    if args.mode == "sandbox":
        return run_sandbox(args, manifest)
    if args.mode == "api":
        return run_api(args, manifest)
    parser.print_help()
    return 2


if __name__ == "__main__":
    sys.exit(main())
