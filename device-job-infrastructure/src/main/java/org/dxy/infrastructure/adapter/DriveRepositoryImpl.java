package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.converter.DriveMapper;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl implements DriveRepository {

    private final DriveService driveService;
    private final DriveMapper driveMapper;

    @Override
    public Drive getById(DriveId driveId) {
        DrivePO po = driveService.getById(driveId.value());
        if (po == null) return null;
        return driveMapper.toDomain(po);
    }

    @Override
    public void save(Drive drive) {
        DrivePO po = driveMapper.toPO(drive);
        driveService.updateById(po);
    }
}
