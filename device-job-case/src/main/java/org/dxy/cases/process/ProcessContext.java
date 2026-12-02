package org.dxy.cases.process;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 流程动作上下文：由启动上下文构造，供阶段类读取业务资源。
 */
public final class ProcessContext {

    private final TaskId taskId;
    private final DeviceId deviceId;
    private final DiscId discId;
    private final DriveId driveId;
    private final LogicalDiscId logicalDiscId;
    private final DiscPosition sourceLocation;
    private final DiscPosition homeLocation;
    private final MigrateReturnMode migrateReturnMode;
    private final boolean discAlreadyInDrive;

    private ProcessContext(ProcessStartContext start) {
        this.taskId = start.getTaskId();
        this.deviceId = start.getDeviceId();
        this.discId = start.getDiscId();
        this.driveId = start.getDriveId();
        this.logicalDiscId = start.getLogicalDiscId();
        this.sourceLocation = start.getSourceLocation();
        this.homeLocation = start.getHomeLocation();
        this.migrateReturnMode = start.getMigrateReturnMode();
        this.discAlreadyInDrive = start.isDiscAlreadyInDrive();
    }

    public static ProcessContext of(ProcessStartContext start) {
        if (start == null) {
            throw new IllegalArgumentException("流程启动上下文不能为空");
        }
        return new ProcessContext(start);
    }

    public TaskId taskId() {
        return taskId;
    }

    public DeviceId deviceId() {
        return deviceId;
    }

    public Long deviceIdRaw() {
        return deviceId != null ? deviceId.value() : null;
    }

    public DiscId discId() {
        return discId;
    }

    public Long discIdRaw() {
        return discId != null ? discId.value() : null;
    }

    public DriveId driveId() {
        return driveId;
    }

    public Long driveIdRaw() {
        return driveId != null ? driveId.value() : null;
    }

    public LogicalDiscId logicalDiscId() {
        return logicalDiscId;
    }

    public Long logicalDiscIdRaw() {
        return logicalDiscId != null ? logicalDiscId.value() : null;
    }

    public DiscPosition sourceLocation() {
        return sourceLocation;
    }

    public DiscPosition homeLocation() {
        return homeLocation;
    }

    public MigrateReturnMode migrateReturnMode() {
        return migrateReturnMode != null ? migrateReturnMode : MigrateReturnMode.RETURN_DISC;
    }

    public boolean discAlreadyInDrive() {
        return discAlreadyInDrive;
    }
}
