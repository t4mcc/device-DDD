package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.DriveAggregate;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.List;

public interface DriveRepository {
    DriveAggregate getById(DriveId driveId);

    DriveAggregate findIdleDrive();
}
