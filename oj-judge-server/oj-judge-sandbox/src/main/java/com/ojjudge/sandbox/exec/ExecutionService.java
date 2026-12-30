package com.ojjudge.sandbox.exec;

import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.model.Ulimit;
import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.common.sandbox.CaseExecResult;
import com.ojjudge.common.sandbox.CaseExecStatus;
import com.ojjudge.common.sandbox.CompileResult;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.common.sandbox.ExecuteRequest;
import com.ojjudge.common.sandbox.ExecuteResponse;
import com.ojjudge.sandbox.config.SandboxProperties;
import com.ojjudge.sandbox.docker.DockerGateway;
import com.ojjudge.sandbox.docker.DockerProbe;
import com.ojjudge.sandbox.docker.WorkspaceStore;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * 并发控制、编译运行编排与清理。
 *
 * @author jacobzp
 */
@Service
public class ExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ExecutionService.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int COMPILE_OUTPUT_LIMIT = 1024 * 1024;
    private static final int COMPILE_KEEP_BYTES = 16 * 1024;
    private static final int RUN_STDERR_LIMIT = 1024 * 1024;

    private final SandboxProperties properties;
    private final DockerProbe dockerProbe;
    private final DockerGateway docker;
    private final WorkspaceStore workspace;
    private final ExecuteRequestValidator validator;
    private final Semaphore permits;
    private final Set<String> activeExecIds = ConcurrentHashMap.newKeySet();

    public ExecutionService(
            SandboxProperties properties,
            DockerProbe dockerProbe,
            DockerGateway docker,
            WorkspaceStore workspace,
            ExecuteRequestValidator validator) {
        this.properties = properties;
        this.dockerProbe = dockerProbe;
        this.docker = docker;
        this.workspace = workspace;
        this.validator = validator;
        this.permits = new Semaphore(Math.max(1, properties.getConcurrency()));
    }

    public Set<String> activeExecIds() {
        return activeExecIds;
    }

    public ExecuteResponse execute(ExecuteRequest request) {
        validator.validate(request);
        boolean acquired;
        try {
            acquired =
                    permits.tryAcquire(
                            properties.getAcquireTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw DockerGateway.unavailable("等待执行许可被中断");
        }
        if (!acquired) {
            throw DockerGateway.unavailable("沙箱并发已满");
        }
        Instant deadline = Instant.now().plus(properties.getTotalTimeout());
        String execId = workspace.newExecId();
        String compileId = null;
        String runId = null;
        activeExecIds.add(execId);
        try {
            ensureDockerReady();
            workspace.prepare(execId, request.language(), request.code(), request.cases());
            compileId = startCompileContainer(execId, request.submissionId());
            CompileOutcome compile = compile(compileId, execId, request, deadline);
            docker.removeContainer(compileId);
            compileId = null;
            if (!compile.success()) {
                return new ExecuteResponse(new CompileResult(false, compile.message()), List.of());
            }
            workspace.normalizeArtifacts(execId);
            runId = startRunContainer(execId, request);
            List<CaseExecResult> results = new ArrayList<>();
            long stdoutTotal = 0;
            for (ExecuteCase item : request.cases()) {
                ensureDeadline(deadline);
                CaseExecResult result = runCase(runId, execId, request, item, deadline);
                if (result.status() == CaseExecStatus.OK) {
                    stdoutTotal +=
                            result.stdout() == null
                                    ? 0
                                    : result.stdout()
                                            .getBytes(java.nio.charset.StandardCharsets.UTF_8)
                                            .length;
                    if (stdoutTotal > JudgeLimits.STDOUT_TOTAL_MAX_BYTES) {
                        result =
                                new CaseExecResult(
                                        result.seq(),
                                        CaseExecStatus.OLE,
                                        "",
                                        result.stderr(),
                                        result.timeUsedMs(),
                                        result.memoryUsedKb(),
                                        result.exitCode());
                    }
                }
                results.add(result);
                if (result.status() != CaseExecStatus.OK) {
                    break;
                }
            }
            return new ExecuteResponse(new CompileResult(true, ""), results);
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Sandbox execution failed, execId={}", execId, ex);
            throw DockerGateway.unavailable("运行器故障");
        } finally {
            docker.removeContainer(compileId);
            docker.removeContainer(runId);
            workspace.deleteExecDir(execId);
            activeExecIds.remove(execId);
            permits.release();
        }
    }

    private void ensureDockerReady() {
        String dockerStatus = dockerProbe.probe();
        if ("IMAGE_MISSING".equals(dockerStatus)) {
            throw DockerGateway.unavailable("运行时镜像缺失");
        }
        if (!"UP".equals(dockerStatus)) {
            throw DockerGateway.unavailable("Docker 不可用");
        }
        workspace.ensureHelper();
    }

    private String startCompileContainer(String execId, String submissionId) {
        long memory = properties.getCompileMemoryMb() * 1024L * 1024L;
        DockerGateway.CreateSpec spec =
                new DockerGateway.CreateSpec(
                        "oj-exec-c-" + execId,
                        new String[] {"sleep", "600"},
                        "/workspace",
                        docker.labels(DockerGateway.ROLE_EXEC, submissionId),
                        List.of(
                                docker.volumeMount(execId + "/box", "/workspace", false),
                                docker.volumeMount(execId + "/cio", "/io", false)),
                        memory,
                        128L,
                        "rw,nosuid,nodev,exec,size=256m",
                        compileUlimits(),
                        true);
        return docker.createAndStart(spec);
    }

    private String startRunContainer(String execId, ExecuteRequest request) {
        long memory =
                LanguageSpec.containerMemoryBytes(request.language(), request.memoryLimitKb());
        DockerGateway.CreateSpec spec =
                new DockerGateway.CreateSpec(
                        "oj-exec-r-" + execId,
                        new String[] {"sleep", "600"},
                        "/workspace",
                        docker.labels(DockerGateway.ROLE_EXEC, request.submissionId()),
                        List.of(
                                docker.volumeMount(execId + "/box", "/workspace", true),
                                docker.volumeMount(execId + "/io", "/io", false)),
                        memory,
                        64L,
                        "rw,nosuid,nodev,noexec,size=16m",
                        runUlimits(request.memoryLimitKb()),
                        true);
        return docker.createAndStart(spec);
    }

    private CompileOutcome compile(
            String containerId, String execId, ExecuteRequest request, Instant deadline) {
        ensureDeadline(deadline);
        if (request.language() == JudgeLanguage.go) {
            docker.exec(
                    containerId,
                    new String[] {"cp", "-r", "/opt/oj/go-cache", "/tmp/go-cache"},
                    "10001:10001",
                    "/workspace",
                    Duration.ofSeconds(20));
            docker.exec(
                    containerId,
                    new String[] {"chmod", "-R", "u+w", "/tmp/go-cache"},
                    "10001:10001",
                    "/workspace",
                    Duration.ofSeconds(20));
        }
        long cpuMs = properties.getCompileCpuLimit().toMillis();
        long wallMs = properties.getCompileWallLimit().toMillis();
        String[] runner =
                LanguageSpec.runnerCommand(
                        cpuMs,
                        wallMs,
                        COMPILE_OUTPUT_LIMIT,
                        COMPILE_OUTPUT_LIMIT,
                        "/dev/null",
                        "/io/compile.out",
                        "/io/compile.err",
                        LanguageSpec.compileEnv(request.language()),
                        LanguageSpec.compileCommand(request.language()));
        DockerGateway.ExecOutcome outcome =
                docker.exec(
                        containerId,
                        runner,
                        "root",
                        "/workspace",
                        Duration.ofMillis(wallMs + 5000));
        RunnerStats stats = parseRunner(outcome);
        byte[] errBytes = workspace.readCompileFile(execId, "compile.err", COMPILE_KEEP_BYTES);
        byte[] outBytes = workspace.readCompileFile(execId, "compile.out", COMPILE_KEEP_BYTES);
        String message = Utf8Texts.decode(concat(errBytes, outBytes));
        if (stats == null) {
            return compileMissingRunner(containerId, outcome, message);
        }
        if (stats.timeoutOrFalse() || stats.cpuMsOrZero() > cpuMs) {
            return CompileOutcome.fail(prefix("编译超时", message));
        }
        if (stats.oomOrFalse()) {
            return CompileOutcome.fail(prefix("编译内存不足", message));
        }
        if (stats.outputExceededOrFalse()) {
            return CompileOutcome.fail(prefix("编译输出超限", message));
        }
        if (stats.exitCodeOrZero() != 0) {
            return CompileOutcome.fail(prefix("编译失败", message));
        }
        String artifact = LanguageSpec.artifactFile(request.language());
        if (!workspace.artifactExists(execId, artifact)) {
            if (request.language() == JudgeLanguage.java) {
                return CompileOutcome.fail("类名必须为 Main，且不能声明 package");
            }
            return CompileOutcome.fail(prefix("编译失败", message));
        }
        if (LanguageSpec.requiresExecutableArtifact(request.language())
                && !workspace.artifactExecutable(execId, artifact)) {
            return CompileOutcome.fail(prefix("编译失败", "未生成可执行文件"));
        }
        return CompileOutcome.ok();
    }

    private CompileOutcome compileMissingRunner(
            String containerId, DockerGateway.ExecOutcome outcome, String message) {
        InspectContainerResponse inspect = safeInspect(containerId);
        if (inspect != null && Boolean.TRUE.equals(inspect.getState().getOOMKilled())) {
            return CompileOutcome.fail(prefix("编译内存不足", message));
        }
        if (outcome.timedOut()) {
            log.warn("Compile runner timed out");
            return CompileOutcome.fail(prefix("编译超时", message));
        }
        throw DockerGateway.unavailable("运行器故障");
    }

    private CaseExecResult runCase(
            String containerId,
            String execId,
            ExecuteRequest request,
            ExecuteCase item,
            Instant deadline) {
        ensureDeadline(deadline);
        int outputLimit = ExecuteRequestValidator.outputLimit(item);
        int timeLimit = request.timeLimitMs();
        long wallMs = 2L * timeLimit + 1000L;
        String[] runner =
                LanguageSpec.runnerCommand(
                        timeLimit,
                        wallMs,
                        outputLimit,
                        RUN_STDERR_LIMIT,
                        "/io/" + item.seq() + ".in",
                        "/io/" + item.seq() + ".out",
                        "/io/" + item.seq() + ".err",
                        List.of(),
                        LanguageSpec.runCommand(request.language(), request.memoryLimitKb()));
        DockerGateway.ExecOutcome outcome =
                docker.exec(
                        containerId,
                        runner,
                        "root",
                        "/workspace",
                        Duration.ofMillis(wallMs + 5000));
        byte[] stdoutBytes = workspace.readIoFile(execId, item.seq() + ".out", outputLimit + 1);
        byte[] stderrBytes =
                workspace.readIoFile(execId, item.seq() + ".err", JudgeLimits.STDERR_MAX_BYTES);
        String stderr = Utf8Texts.decode(stderrBytes);
        RunnerStats stats = parseRunner(outcome);
        long threshold =
                LanguageSpec.memoryThresholdKb(request.language(), request.memoryLimitKb());
        if (stats == null) {
            return missingRunnerResult(
                    containerId, outcome, item.seq(), timeLimit, threshold, stderr);
        }
        CaseExecStatus status =
                CaseStatusResolver.resolve(request.language(), stats, timeLimit, threshold, stderr);
        String stdout = status == CaseExecStatus.OK ? Utf8Texts.decode(stdoutBytes) : "";
        int timeUsed = CaseStatusResolver.timeUsedMs(stats, status, timeLimit);
        int memoryUsed = (int) Math.min(stats.maxRssKbOrZero(), Integer.MAX_VALUE);
        if (status == CaseExecStatus.MLE && memoryUsed <= 0) {
            memoryUsed = (int) threshold;
        }
        return new CaseExecResult(
                item.seq(), status, stdout, stderr, timeUsed, memoryUsed, stats.exitCodeOrZero());
    }

    private CaseExecResult missingRunnerResult(
            String containerId,
            DockerGateway.ExecOutcome outcome,
            int seq,
            int timeLimit,
            long threshold,
            String stderr) {
        InspectContainerResponse inspect = safeInspect(containerId);
        if (inspect != null && Boolean.TRUE.equals(inspect.getState().getOOMKilled())) {
            return new CaseExecResult(
                    seq, CaseExecStatus.MLE, "", stderr, timeLimit, (int) threshold, 137);
        }
        if (outcome.timedOut()) {
            log.warn("Run runner timed out, seq={}", seq);
            return new CaseExecResult(seq, CaseExecStatus.TLE, "", stderr, timeLimit, 0, 137);
        }
        throw DockerGateway.unavailable("运行器故障");
    }

    private RunnerStats parseRunner(DockerGateway.ExecOutcome outcome) {
        if (outcome == null || outcome.timedOut() || outcome.exitCode() != 0) {
            return null;
        }
        String stdout = outcome.stdout() == null ? "" : outcome.stdout().trim();
        int idx = stdout.lastIndexOf('{');
        if (idx < 0) {
            return null;
        }
        try {
            return JSON.readValue(stdout.substring(idx), RunnerStats.class);
        } catch (Exception ex) {
            log.warn("Failed to parse runner JSON");
            return null;
        }
    }

    private InspectContainerResponse safeInspect(String containerId) {
        try {
            return docker.inspect(containerId);
        } catch (Exception ex) {
            return null;
        }
    }

    private void ensureDeadline(Instant deadline) {
        if (Instant.now().isAfter(deadline)) {
            throw DockerGateway.unavailable("执行总时限耗尽");
        }
    }

    private static Ulimit[] compileUlimits() {
        return new Ulimit[] {
            new Ulimit("nofile", 256L, 256L),
            new Ulimit("core", 0L, 0L),
            new Ulimit("fsize", 128L * 1024 * 1024, 128L * 1024 * 1024)
        };
    }

    private static Ulimit[] runUlimits(int memoryLimitKb) {
        long stack = memoryLimitKb * 1024L;
        return new Ulimit[] {
            new Ulimit("nofile", 256L, 256L),
            new Ulimit("core", 0L, 0L),
            new Ulimit("fsize", 16L * 1024 * 1024, 16L * 1024 * 1024),
            new Ulimit("stack", stack, stack)
        };
    }

    private static String prefix(String reason, String message) {
        String body = message == null ? "" : message.trim();
        String combined = body.isEmpty() ? reason : reason + "\n" + body;
        return Utf8Texts.truncateChars(combined, JudgeLimits.COMPILE_MESSAGE_MAX_CHARS);
    }

    private static byte[] concat(byte[] first, byte[] second) {
        byte[] a = first == null ? new byte[0] : first;
        byte[] b = second == null ? new byte[0] : second;
        byte[] out = new byte[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private record CompileOutcome(boolean success, String message) {
        static CompileOutcome ok() {
            return new CompileOutcome(true, "");
        }

        static CompileOutcome fail(String message) {
            return new CompileOutcome(false, message);
        }
    }
}
