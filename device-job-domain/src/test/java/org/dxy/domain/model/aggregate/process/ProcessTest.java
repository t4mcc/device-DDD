package org.dxy.domain.model.aggregate.process;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.process.spec.BurnProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.model.vo.id.TaskId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessTest {

    private final ProcessId processId = ProcessId.builder().value(1L).build();
    private final TaskId taskId = TaskId.builder().value(2L).build();

    private Process burnProcess() {
        return Process.create(processId, taskId, new BurnProcessSpec(
                DiscId.builder().value(10L).build(),
                DriveId.builder().value(20L).build(),
                LogicalDiscId.builder().value(30L).build()));
    }

    @Test
    void createsRunningProcessWithSpecType() {
        Process process = burnProcess();

        assertEquals(ProcessStatus.RUNNING, process.getStatus());
        assertEquals(ProcessType.BURN, process.getProcessType());
        assertEquals(0, process.getAttemptCount());
        assertTrue(process.isRunning());
        assertFalse(process.isTerminal());
    }

    @Test
    void completesRunningProcess() {
        Process process = burnProcess();

        process.complete();

        assertEquals(ProcessStatus.COMPLETED, process.getStatus());
        assertTrue(process.isTerminal());
    }

    @Test
    void duplicateCompleteIsIdempotent() {
        Process process = burnProcess();
        process.complete();

        process.complete();

        assertEquals(ProcessStatus.COMPLETED, process.getStatus());
    }

    @Test
    void completingFailedProcessIsRejected() {
        Process process = burnProcess();
        process.fail();

        assertThrows(DomainException.class, process::complete);
    }

    @Test
    void failingCompletedProcessIsRejected() {
        Process process = burnProcess();
        process.complete();

        assertThrows(DomainException.class, process::fail);
    }

    @Test
    void duplicateFailIsIdempotent() {
        Process process = burnProcess();
        process.fail();

        process.fail();

        assertEquals(ProcessStatus.FAILED, process.getStatus());
    }

    @Test
    void markUnknownKeepsProcessOpenForManualOrFailure() {
        Process process = burnProcess();

        process.markUnknown();

        assertEquals(ProcessStatus.UNKNOWN, process.getStatus());
        assertFalse(process.isTerminal());

        process.fail();
        assertEquals(ProcessStatus.FAILED, process.getStatus());
    }

    @Test
    void requireManualFromUnknownIsIdempotent() {
        Process process = burnProcess();
        process.markUnknown();

        process.requireManual();
        process.requireManual();

        assertEquals(ProcessStatus.MANUAL_REQUIRED, process.getStatus());
        assertFalse(process.isTerminal());
    }

    @Test
    void cancelRunningProcessIsIdempotent() {
        Process process = burnProcess();

        process.cancel();
        process.cancel();

        assertEquals(ProcessStatus.CANCELLED, process.getStatus());
        assertTrue(process.isTerminal());
    }

    @Test
    void loadPreservesStatusAndAttemptCount() {
        Process loaded = Process.load(processId, taskId,
                new MoveProcessSpec(DiscId.builder().value(10L).build(),
                        DeviceId.builder().value(40L).build(), null, null),
                ProcessStatus.UNKNOWN, 3);

        assertEquals(ProcessStatus.UNKNOWN, loaded.getStatus());
        assertEquals(3, loaded.getAttemptCount());
        assertEquals(ProcessType.MOVE, loaded.getProcessType());
        assertFalse(loaded.isTerminal());
    }
}
