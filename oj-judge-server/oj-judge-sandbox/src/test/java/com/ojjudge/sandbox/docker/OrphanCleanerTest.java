package com.ojjudge.sandbox.docker;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ojjudge.sandbox.exec.ExecutionService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 残留清理：启动清理只应执行一次，后续定时清理不得重建辅助容器。
 *
 * @author jacobzp
 */
@ExtendWith(MockitoExtension.class)
class OrphanCleanerTest {

    @Mock private DockerGateway docker;
    @Mock private WorkspaceStore workspace;
    @Mock private DockerProbe dockerProbe;
    @Mock private ExecutionService executionService;

    private OrphanCleaner cleaner;

    @BeforeEach
    void setUp() {
        cleaner = new OrphanCleaner(docker, workspace, dockerProbe, executionService);
    }

    @Test
    void scheduledCleanAfterStartupDoesNotResetHelper() {
        stubDockerUp();
        cleaner.clean(true);
        cleaner.clean(false);

        verify(workspace, times(1)).resetHelper();
        verify(workspace, times(1)).ensureHelper();
        verify(workspace, times(2)).listExecDirs();
    }

    @Test
    void firstScheduledCleanPerformsStartupWhenRunnerMissed() {
        stubDockerUp();
        cleaner.clean(false);
        cleaner.clean(false);

        verify(workspace, times(1)).resetHelper();
        verify(workspace, times(1)).ensureHelper();
        verify(workspace, times(2)).listExecDirs();
    }

    @Test
    void dockerDownDoesNotMarkStartupCleaned() {
        when(dockerProbe.probe()).thenReturn("DOWN");
        cleaner.clean(true);
        verify(workspace, never()).resetHelper();
        verify(docker, never()).listOwnedContainers();

        stubDockerUp();
        cleaner.clean(false);
        verify(workspace, times(1)).resetHelper();
        verify(workspace, times(1)).ensureHelper();
    }

    private void stubDockerUp() {
        when(dockerProbe.probe()).thenReturn("UP");
        when(docker.listOwnedContainers()).thenReturn(List.of());
        when(workspace.listExecDirs()).thenReturn(List.of());
        when(executionService.activeExecIds()).thenReturn(Set.of());
    }
}
