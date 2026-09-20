package org.dxy.domain.model.strategy;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

public record AllocationCommand(
        TaskId taskId,
        DiscId discId,
        DriveId driveId
) {
    public static AllocationCommand withDiscAndDrive(TaskId taskId, DiscId discId, DriveId driveId) {
        return new AllocationCommand(taskId, discId, driveId);
    }

    public static AllocationCommand withDiscOnly(TaskId taskId, DiscId discId) {
        return new AllocationCommand(taskId, discId, null);
    }

    public static AllocationCommand withDriveOnly(TaskId taskId, DriveId driveId) {
        return new AllocationCommand(taskId, null, driveId);
    }

    public static AllocationCommand autoDiscover(TaskId taskId) {
        return new AllocationCommand(taskId, null, null);
    }

    public boolean isExplicitAllocation() {
        return discId != null || driveId != null;
    }
}