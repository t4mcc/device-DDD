package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.DriveAggregate;
import org.dxy.domain.model.vo.id.DriveId;

public interface DriveRepository {
    DriveAggregate getById(DriveId driveId);
}
