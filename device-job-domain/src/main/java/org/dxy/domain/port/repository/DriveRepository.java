package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.List;

public interface DriveRepository {

    Drive getById(DriveId driveId);

    void save(Drive drive);

    List<Drive> findIdle();
}
