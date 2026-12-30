package com.ojjudge.sandbox.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.command.InspectExecResponse;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.Capability;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.LogConfig;
import com.github.dockerjava.api.model.Mount;
import com.github.dockerjava.api.model.MountType;
import com.github.dockerjava.api.model.StreamType;
import com.github.dockerjava.api.model.Ulimit;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.sandbox.config.SandboxProperties;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 封装 docker-java 调用。命令一律使用固定参数数组，不经过 shell。
 *
 * @author jacobzp
 */
@Component
public class DockerGateway {

    private static final Logger log = LoggerFactory.getLogger(DockerGateway.class);

    public static final String LABEL_SANDBOX = "oj.sandbox";
    public static final String LABEL_OWNER = "oj.sandbox.owner";
    public static final String LABEL_ROLE = "oj.sandbox.role";
    public static final String LABEL_SUBMISSION = "oj.submission";
    public static final String ROLE_HELPER = "helper";
    public static final String ROLE_EXEC = "exec";

    private final DockerClientManager clientManager;
    private final SandboxProperties properties;

    public DockerGateway(DockerClientManager clientManager, SandboxProperties properties) {
        this.clientManager = clientManager;
        this.properties = properties;
    }

    public DockerClient client() {
        return clientManager.client();
    }

    public void ensureVolume() {
        boolean exists =
                client().listVolumesCmd().exec().getVolumes() != null
                        && client().listVolumesCmd().exec().getVolumes().stream()
                                .anyMatch(
                                        volume -> properties.getVolume().equals(volume.getName()));
        if (!exists) {
            client().createVolumeCmd().withName(properties.getVolume()).exec();
        }
    }

    public boolean imageExists() {
        try {
            client().inspectImageCmd(properties.getImage()).exec();
            return true;
        } catch (NotFoundException ex) {
            return false;
        }
    }

    public String createAndStart(CreateSpec spec) {
        HostConfig hostConfig =
                HostConfig.newHostConfig()
                        .withNetworkMode("none")
                        .withReadonlyRootfs(true)
                        .withPrivileged(false)
                        .withSecurityOpts(List.of("no-new-privileges:true"))
                        .withNanoCPUs(1_000_000_000L)
                        .withPidsLimit(spec.pidsLimit())
                        .withMemory(spec.memoryBytes())
                        .withMemorySwap(spec.memoryBytes())
                        .withIpcMode("none")
                        .withLogConfig(new LogConfig(LogConfig.LoggingType.NONE, Map.of()))
                        .withTmpFs(Map.of("/tmp", spec.tmpfs()))
                        .withMounts(spec.mounts())
                        .withUlimits(spec.ulimits());
        if (spec.dropAllCaps()) {
            hostConfig
                    .withCapDrop(Capability.ALL)
                    .withCapAdd(Capability.SETUID, Capability.SETGID, Capability.KILL);
        }
        CreateContainerResponse created =
                client().createContainerCmd(properties.getImage())
                        .withName(spec.name())
                        .withCmd(spec.cmd())
                        .withWorkingDir(spec.workingDir())
                        .withLabels(spec.labels())
                        .withHostConfig(hostConfig)
                        .exec();
        client().startContainerCmd(created.getId()).exec();
        return created.getId();
    }

    public Mount volumeMount(String subpath, String target, boolean readOnly) {
        return new Mount()
                .withType(MountType.VOLUME)
                .withSource(properties.getVolume())
                .withTarget(target)
                .withReadOnly(readOnly)
                .withVolumeOptions(new SubpathVolumeOptions(subpath));
    }

    public Mount volumeMountAll(String target) {
        return new Mount()
                .withType(MountType.VOLUME)
                .withSource(properties.getVolume())
                .withTarget(target)
                .withReadOnly(false)
                .withVolumeOptions(new VolumeOptionsNoCopy());
    }

    public void copyToContainer(String containerId, String remotePath, InputStream tar) {
        client().copyArchiveToContainerCmd(containerId)
                .withRemotePath(remotePath)
                .withTarInputStream(tar)
                .withCopyUIDGID(true)
                .exec();
    }

    public InputStream copyFromContainer(String containerId, String resource) {
        return client().copyArchiveFromContainerCmd(containerId, resource).exec();
    }

    public ExecOutcome exec(
            String containerId, String[] cmd, String user, String workingDir, Duration timeout) {
        ExecCreateCmdResponse created =
                client().execCreateCmd(containerId)
                        .withCmd(cmd)
                        .withAttachStdout(true)
                        .withAttachStderr(true)
                        .withUser(user)
                        .withWorkingDir(workingDir)
                        .exec();
        CollectingCallback callback = new CollectingCallback();
        client().execStartCmd(created.getId()).exec(callback);
        boolean finished;
        try {
            finished = callback.awaitCompletion(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable("沙箱执行被中断");
        }
        if (!finished) {
            try {
                callback.close();
            } catch (Exception ignored) {
                // 超时后关闭回调即可，容器由上层销毁。
            }
            return ExecOutcome.timeout();
        }
        InspectExecResponse inspect = client().inspectExecCmd(created.getId()).exec();
        Integer exitCode = inspect.getExitCode();
        return new ExecOutcome(
                false,
                exitCode == null ? -1 : exitCode,
                callback.stdout.toString(StandardCharsets.UTF_8),
                callback.stderr.toString(StandardCharsets.UTF_8));
    }

    public InspectContainerResponse inspect(String containerId) {
        return client().inspectContainerCmd(containerId).exec();
    }

    public void removeContainer(String containerId) {
        if (containerId == null) {
            return;
        }
        try {
            client().removeContainerCmd(containerId).withForce(true).exec();
        } catch (NotFoundException ignored) {
            // 已经不存在。
        } catch (Exception ex) {
            log.warn("Failed to remove container {}: {}", containerId, ex.toString());
        }
    }

    public List<ListedContainer> listOwnedContainers() {
        List<ListedContainer> result = new ArrayList<>();
        client().listContainersCmd()
                .withShowAll(true)
                .withLabelFilter(
                        Map.of(LABEL_SANDBOX, "true", LABEL_OWNER, properties.getInstanceId()))
                .exec()
                .forEach(container ->
                        result.add(
                                new ListedContainer(
                                        container.getId(),
                                        container.getLabels(),
                                        container.getCreated() == null
                                                ? 0L
                                                : container.getCreated() * 1000L)));
        return result;
    }

    public Map<String, String> labels(String role, String submissionId) {
        return Map.of(
                LABEL_SANDBOX,
                "true",
                LABEL_OWNER,
                properties.getInstanceId(),
                LABEL_ROLE,
                role,
                LABEL_SUBMISSION,
                submissionId == null ? "" : submissionId);
    }

    public static BizException unavailable(String message) {
        return new BizException(ErrorCode.JUDGE_UNAVAILABLE, message);
    }

    public record CreateSpec(
            String name,
            String[] cmd,
            String workingDir,
            Map<String, String> labels,
            List<Mount> mounts,
            long memoryBytes,
            long pidsLimit,
            String tmpfs,
            Ulimit[] ulimits,
            boolean dropAllCaps) {}

    public record ExecOutcome(boolean timedOut, int exitCode, String stdout, String stderr) {
        static ExecOutcome timeout() {
            return new ExecOutcome(true, -1, "", "");
        }
    }

    public record ListedContainer(String id, Map<String, String> labels, long createdAtMs) {}

    private static final class VolumeOptionsNoCopy
            extends com.github.dockerjava.api.model.VolumeOptions {
        private VolumeOptionsNoCopy() {
            withNoCopy(true);
        }
    }

    private static final class CollectingCallback
            extends com.github.dockerjava.api.async.ResultCallbackTemplate<
                    CollectingCallback, Frame> {
        private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        @Override
        public void onNext(Frame frame) {
            if (frame == null || frame.getPayload() == null) {
                return;
            }
            try {
                if (frame.getStreamType() == StreamType.STDERR) {
                    stderr.write(frame.getPayload());
                } else if (frame.getStreamType() == StreamType.STDOUT
                        || frame.getStreamType() == StreamType.RAW) {
                    stdout.write(frame.getPayload());
                }
            } catch (Exception ignored) {
                // ByteArrayOutputStream 不会抛出 IOException。
            }
        }
    }
}
