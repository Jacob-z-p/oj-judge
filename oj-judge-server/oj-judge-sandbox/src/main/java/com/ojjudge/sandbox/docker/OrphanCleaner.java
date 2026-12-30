package com.ojjudge.sandbox.docker;

import com.ojjudge.sandbox.exec.ExecutionService;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 按实例标签清理遗留容器和工作目录。只处理本实例资源。
 *
 * @author jacobzp
 */
@Component
public class OrphanCleaner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OrphanCleaner.class);
    private static final Duration STALE_AGE = Duration.ofMinutes(10);

    private final DockerGateway docker;
    private final WorkspaceStore workspace;
    private final DockerProbe dockerProbe;
    private final ExecutionService executionService;
    private final AtomicBoolean startupCleaned = new AtomicBoolean(false);

    public OrphanCleaner(
            DockerGateway docker,
            WorkspaceStore workspace,
            DockerProbe dockerProbe,
            @Lazy ExecutionService executionService) {
        this.docker = docker;
        this.workspace = workspace;
        this.dockerProbe = dockerProbe;
        this.executionService = executionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        clean(true);
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 300_000)
    public void scheduledClean() {
        clean(false);
    }

    public void clean(boolean startup) {
        try {
            if (!"UP".equals(dockerProbe.probe()) && !"IMAGE_MISSING".equals(dockerProbe.probe())) {
                return;
            }
            // 启动清理会重建辅助容器并删除本实例全部工作目录，只能执行一次。
            // ApplicationRunner 传入 startup=true 时也必须置位，否则首次定时清理会再次走启动分支。
            if (startup || !startupCleaned.get()) {
                removeOwnedContainers(true);
                workspace.resetHelper();
                if ("UP".equals(dockerProbe.probe())) {
                    workspace.ensureHelper();
                    removeWorkDirs(true);
                }
                startupCleaned.set(true);
                return;
            }
            removeOwnedContainers(false);
            if ("UP".equals(dockerProbe.probe())) {
                removeWorkDirs(false);
            }
        } catch (Exception ex) {
            log.warn("Orphan cleanup skipped: {}", ex.toString());
        }
    }

    private void removeOwnedContainers(boolean startup) {
        long now = System.currentTimeMillis();
        for (DockerGateway.ListedContainer container : docker.listOwnedContainers()) {
            String role =
                    container.labels() == null
                            ? ""
                            : container.labels().getOrDefault(DockerGateway.LABEL_ROLE, "");
            if (DockerGateway.ROLE_HELPER.equals(role) && !startup) {
                continue;
            }
            if (!startup
                    && DockerGateway.ROLE_EXEC.equals(role)
                    && now - container.createdAtMs() < STALE_AGE.toMillis()) {
                continue;
            }
            docker.removeContainer(container.id());
        }
    }

    private void removeWorkDirs(boolean startup) {
        Set<String> active = new HashSet<>(executionService.activeExecIds());
        for (String execId : workspace.listExecDirs()) {
            if (active.contains(execId)) {
                continue;
            }
            if (startup || workspace.execDirOlderThan(execId, STALE_AGE)) {
                workspace.deleteExecDir(execId);
            }
        }
    }
}
