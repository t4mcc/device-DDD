package org.dxy.domain.model.strategy;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

public record AllocationResult(
        boolean success,
        DiscId discId,
        DriveId driveId,
        String errorCode,
        String errorMessage
) {
    public static AllocationResult success(DiscId discId, DriveId driveId) {
        return new AllocationResult(true, discId, driveId, null, null);
    }

    public static AllocationResult failure(String errorCode, String errorMessage) {
        return new AllocationResult(false, null, null, errorCode, errorMessage);
    }
}