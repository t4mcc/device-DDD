package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.List;

public interface DriveRepository {

    Drive getById(DriveId driveId);

    List<Drive> findAvailable();

    void lock(DriveId driveId);

    void unlock(DriveId driveId);

    void update(Drive drive);
}
