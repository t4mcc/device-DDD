package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl implements DriveRepository {

    private final DriveService driveService;
    private final DriveConverter driveConverter;

    @Override
    public Drive getById(DriveId driveId) {
        DrivePO po = driveService.getById(driveId.value());
        if (po == null) return null;
        return driveConverter.toDomain(po);
    }

    @Override
    public void save(Drive drive) {
        DrivePO po = driveConverter.toPO(drive);
        driveService.updateById(po);
    }

    @Override
    public List<Drive> findIdle() {
        return driveService.list().stream()
                .filter(po -> "IDLE".equals(po.getStatus()))
                .map(driveConverter::toDomain)
                .collect(Collectors.toList());
    }
}
