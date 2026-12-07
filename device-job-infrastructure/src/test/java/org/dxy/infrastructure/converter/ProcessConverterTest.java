package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.BurnProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FetchProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FlipProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ScanProcessSpec;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.ProcessPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProcessConverterTest {

    private final ProcessConverter converter = new ProcessConverter();
    private final ProcessId processId = ProcessId.builder().value(1L).build();
    private final TaskId taskId = TaskId.builder().value(2L).build();
    private final DiscId discId = DiscId.builder().value(10L).build();
    private final DriveId driveId = DriveId.builder().value(20L).build();
    private final DeviceId deviceId = DeviceId.builder().value(40L).build();
    private final LogicalDiscId logicalDiscId = LogicalDiscId.builder().value(30L).build();

    @Test
    void burnRoundTrip() {
        Process process = Process.create(processId, taskId, new BurnProcessSpec(discId, driveId, logicalDiscId));

        ProcessPO po = converter.toPO(process);

        assertEquals("BURN", po.getProcessType());
        assertEquals(10L, po.getDiscId());
        assertEquals(20L, po.getDriveId());
        assertEquals(30L, po.getLogicalDiscId());
        assertRoundTrip(process);
    }

    @Test
    void scanRoundTrip() {
        Process process = Process.create(processId, taskId, new ScanProcessSpec(discId, driveId));

        ProcessPO po = converter.toPO(process);

        assertEquals("SCAN", po.getProcessType());
        assertEquals(10L, po.getDiscId());
        assertEquals(20L, po.getDriveId());
        assertRoundTrip(process);
    }

    @Test
    void moveRoundTripAllowsEmptyLocations() {
        Process process = Process.create(processId, taskId, new MoveProcessSpec(discId, deviceId, null, null));

        ProcessPO po = converter.toPO(process);

        assertEquals("MOVE", po.getProcessType());
        assertEquals(10L, po.getDiscId());
        assertEquals(40L, po.getDeviceId());
        assertNull(po.getSourceLocation());
        assertNull(po.getTargetLocation());
        assertRoundTrip(process);
    }

    @Test
    void fetchRoundTrip() {
        Process process = Process.create(processId, taskId, new FetchProcessSpec(discId, driveId, logicalDiscId));

        ProcessPO po = converter.toPO(process);

        assertEquals("FETCH", po.getProcessType());
        assertEquals(10L, po.getDiscId());
        assertEquals(20L, po.getDriveId());
        assertEquals(30L, po.getLogicalDiscId());
        assertRoundTrip(process);
    }

    @Test
    void flipRoundTrip() {
        Process process = Process.create(processId, taskId, new FlipProcessSpec(discId, "B"));

        ProcessPO po = converter.toPO(process);

        assertEquals("FLIP", po.getProcessType());
        assertEquals(10L, po.getDiscId());
        assertEquals("B", po.getSide());
        assertRoundTrip(process);
    }

    @Test
    void roundTripPreservesUnknownStatus() {
        Process process = Process.create(processId, taskId, new ScanProcessSpec(discId, driveId));
        process.markUnknown();

        Process restored = converter.toDomain(converter.toPO(process));

        assertEquals(ProcessStatus.UNKNOWN, restored.getStatus());
        assertEquals(ProcessType.SCAN, restored.getProcessType());
    }

    private void assertRoundTrip(Process process) {
        Process restored = converter.toDomain(converter.toPO(process));

        assertEquals(process.getProcessId(), restored.getProcessId());
        assertEquals(process.getTaskId(), restored.getTaskId());
        assertEquals(process.getProcessType(), restored.getProcessType());
        assertEquals(process.getStatus(), restored.getStatus());
        assertEquals(process.getAttemptCount(), restored.getAttemptCount());
        assertEquals(process.getSpec(), restored.getSpec());
    }
}
