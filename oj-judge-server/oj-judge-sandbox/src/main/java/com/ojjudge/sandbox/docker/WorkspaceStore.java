package com.ojjudge.sandbox.docker;

import com.github.dockerjava.api.exception.NotFoundException;
import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.sandbox.ExecuteCase;
import com.ojjudge.sandbox.config.SandboxProperties;
import com.ojjudge.sandbox.exec.LanguageSpec;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 通过常驻辅助容器读写命名卷中的本次执行目录。
 *
 * @author jacobzp
 */
@Component
public class WorkspaceStore {

    private static final Logger log = LoggerFactory.getLogger(WorkspaceStore.class);
    private static final Duration HELPER_EXEC_TIMEOUT = Duration.ofSeconds(20);

    private final DockerGateway docker;
    private final SandboxProperties properties;
    private final Object helperLock = new Object();
    private volatile String helperId;

    public WorkspaceStore(DockerGateway docker, SandboxProperties properties) {
        this.docker = docker;
        this.properties = properties;
    }

    public String newExecId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public void ensureHelper() {
        synchronized (helperLock) {
            docker.ensureVolume();
            if (helperId != null && helperAlive(helperId)) {
                return;
            }
            helperId = startHelper();
        }
    }

    public String helperContainerId() {
        ensureHelper();
        return helperId;
    }

    public void prepare(
            String execId, JudgeLanguage language, String code, List<ExecuteCase> cases) {
        ensureHelper();
        String root = "/data/" + execId;
        helperExec("mkdir", "-p", root + "/box", root + "/cio", root + "/io");
        helperExec("chown", "10001:10001", root + "/box");
        helperExec("chmod", "755", root + "/box");
        helperExec("chown", "root:root", root + "/cio", root + "/io");
        helperExec("chmod", "700", root + "/cio", root + "/io");

        List<TarArchives.TarFile> files = new ArrayList<>();
        files.add(
                new TarArchives.TarFile(
                        execId + "/box/" + LanguageSpec.sourceFile(language),
                        TarArchives.utf8(code),
                        0644,
                        10001,
                        10001));
        for (ExecuteCase item : cases) {
            files.add(
                    new TarArchives.TarFile(
                            execId + "/io/" + item.seq() + ".in",
                            TarArchives.utf8(item.input()),
                            0600,
                            0,
                            0));
        }
        try (InputStream tar = TarArchives.pack(files)) {
            docker.copyToContainer(helperContainerId(), "/data", tar);
        } catch (Exception ex) {
            throw DockerGateway.unavailable("写入工作目录失败");
        }
    }

    public void normalizeArtifacts(String execId) {
        String box = "/data/" + execId + "/box";
        helperExec("find", box, "-type", "l", "-delete");
        helperExec(
                "find", box, "(", "-type", "b", "-o", "-type", "c", "-o", "-type", "p", "-o",
                "-type", "s", ")", "-delete");
        helperExec("chown", "-R", "root:root", box);
        helperExec("chmod", "-R", "a+rX,go-w", box);
    }

    public boolean artifactExists(String execId, String fileName) {
        DockerGateway.ExecOutcome outcome =
                helperExecAllowFail("test", "-f", "/data/" + execId + "/box/" + fileName);
        return outcome.exitCode() == 0;
    }

    public boolean artifactExecutable(String execId, String fileName) {
        DockerGateway.ExecOutcome outcome =
                helperExecAllowFail("test", "-x", "/data/" + execId + "/box/" + fileName);
        return outcome.exitCode() == 0;
    }

    public byte[] readIoFile(String execId, String fileName, int maxBytes) {
        try (InputStream tar =
                docker.copyFromContainer(
                        helperContainerId(), "/data/" + execId + "/io/" + fileName)) {
            return TarArchives.readFirstRegularFile(tar, maxBytes);
        } catch (NotFoundException ex) {
            return new byte[0];
        } catch (Exception ex) {
            throw DockerGateway.unavailable("读取运行结果失败");
        }
    }

    public byte[] readCompileFile(String execId, String fileName, int maxBytes) {
        try (InputStream tar =
                docker.copyFromContainer(
                        helperContainerId(), "/data/" + execId + "/cio/" + fileName)) {
            return TarArchives.readFirstRegularFile(tar, maxBytes);
        } catch (NotFoundException ex) {
            return new byte[0];
        } catch (Exception ex) {
            throw DockerGateway.unavailable("读取编译结果失败");
        }
    }

    public void deleteExecDir(String execId) {
        if (execId == null || !execId.matches("[0-9a-f]{32}")) {
            return;
        }
        try {
            helperExec("rm", "-rf", "/data/" + execId);
        } catch (Exception ex) {
            log.warn("Failed to delete work dir {}: {}", execId, ex.toString());
        }
    }

    public List<String> listExecDirs() {
        ensureHelper();
        DockerGateway.ExecOutcome outcome = helperExecAllowFail("ls", "-1", "/data");
        List<String> dirs = new ArrayList<>();
        if (outcome.stdout() == null || outcome.stdout().isBlank()) {
            return dirs;
        }
        for (String line : outcome.stdout().split("\\R")) {
            String name = line.trim();
            if (name.matches("[0-9a-f]{32}")) {
                dirs.add(name);
            }
        }
        return dirs;
    }

    public boolean execDirOlderThan(String execId, Duration age) {
        DockerGateway.ExecOutcome outcome =
                helperExecAllowFail("stat", "-c", "%Y", "/data/" + execId);
        if (outcome.exitCode() != 0) {
            return false;
        }
        try {
            long mtimeSec = Long.parseLong(outcome.stdout().trim());
            return System.currentTimeMillis() - mtimeSec * 1000L >= age.toMillis();
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    public void resetHelper() {
        synchronized (helperLock) {
            if (helperId != null) {
                docker.removeContainer(helperId);
                helperId = null;
            }
        }
    }

    private boolean helperAlive(String id) {
        try {
            return Boolean.TRUE.equals(docker.inspect(id).getState().getRunning());
        } catch (Exception ex) {
            return false;
        }
    }

    private String startHelper() {
        String name = "oj-sandbox-helper-" + sanitize(properties.getInstanceId());
        docker.listOwnedContainers().stream()
                .filter(item -> DockerGateway.ROLE_HELPER.equals(roleOf(item)))
                .forEach(item -> docker.removeContainer(item.id()));
        try {
            docker.client().removeContainerCmd(name).withForce(true).exec();
        } catch (Exception ignored) {
            // 名称可能不存在。
        }
        DockerGateway.CreateSpec spec =
                new DockerGateway.CreateSpec(
                        name,
                        new String[] {"sleep", "infinity"},
                        "/",
                        docker.labels(DockerGateway.ROLE_HELPER, ""),
                        List.of(docker.volumeMountAll("/data")),
                        256L * 1024 * 1024,
                        64L,
                        "rw,nosuid,nodev,size=16m",
                        new com.github.dockerjava.api.model.Ulimit[] {
                            new com.github.dockerjava.api.model.Ulimit("nofile", 256L, 256L),
                            new com.github.dockerjava.api.model.Ulimit("core", 0L, 0L)
                        },
                        false);
        return docker.createAndStart(spec);
    }

    private void helperExec(String... cmd) {
        DockerGateway.ExecOutcome outcome = helperExecAllowFail(cmd);
        if (outcome.timedOut() || outcome.exitCode() != 0) {
            throw DockerGateway.unavailable("辅助容器命令失败");
        }
    }

    private DockerGateway.ExecOutcome helperExecAllowFail(String... cmd) {
        return docker.exec(helperContainerId(), cmd, "root", "/", HELPER_EXEC_TIMEOUT);
    }

    private static String roleOf(DockerGateway.ListedContainer container) {
        if (container.labels() == null) {
            return "";
        }
        return container.labels().getOrDefault(DockerGateway.LABEL_ROLE, "");
    }

    static String sanitize(String instanceId) {
        if (instanceId == null || instanceId.isBlank()) {
            return "default";
        }
        return instanceId.replaceAll("[^a-zA-Z0-9_.-]", "-");
    }
}
