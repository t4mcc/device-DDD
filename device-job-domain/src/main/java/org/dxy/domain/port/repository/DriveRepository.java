package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.entity.Disc;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.function.Consumer;

public interface DriveRepository {
    Drive getById(DriveId driveId);

    Drive findIdleDrive();

    Drive findAndLockIdleDrive(Consumer<Drive> allocateAction);

    void update(Drive drive);
}
