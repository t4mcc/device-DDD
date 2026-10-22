package org.dxy.app.watchdog;

import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.cases.process.TaskProcessManager;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Watchdog：超时实例转人工，未超时不动。
 */
class ProcessWatchdogTest {

    @Test
    void marksExpiredInstancesManualAndIgnoresFuture() {
        ProcessStateStore store = mock(ProcessStateStore.class);
        TaskProcessManager manager = mock(TaskProcessManager.class);
        LocalDateTime now = LocalDateTime.now();
        ProcessInstance expired = ProcessInstance.builder()
                .processId(1L).status(ProcessStatus.RUNNING)
                .currentState("CARRY_TO_TARGET")
                .inFlightAction("CARRY_TO_TARGET")
                .deadline(now.minusMinutes(1))
                .build();
        ProcessInstance future = ProcessInstance.builder()
                .processId(2L).status(ProcessStatus.RUNNING)
                .deadline(now.plusMinutes(10))
                .build();
        when(store.findRunning()).thenReturn(List.of(expired, future));

        new ProcessWatchdog(store, manager).scan();

        verify(manager).markManualRequired(expired, "PROCESS_TIMEOUT");
        verify(manager, never()).markManualRequired(future, "PROCESS_TIMEOUT");
    }
}
