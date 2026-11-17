package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.List;

public interface DriveRepository extends BaseRepository<Drive, DriveId> {

    List<Drive> listIdle();
}
