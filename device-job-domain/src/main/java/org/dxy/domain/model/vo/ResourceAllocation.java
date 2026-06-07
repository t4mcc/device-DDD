package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.Objects;

public record ResourceAllocation(DiscId discId, DriveId driveId) {
    public ResourceAllocation {
        Objects.requireNonNull(discId);
        Objects.requireNonNull(driveId);
    }
}
