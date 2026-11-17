package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.DriveStatus;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 仓储实现：光驱聚合
 */
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl
        extends AbstractRepository<Drive, DriveId, DrivePO, DriveService>
        implements DriveRepository {

    private final DriveService driveService;
    private final DriveConverter driveConverter;

    @Override
    protected DriveService service() { return driveService; }

    @Override
    protected DrivePO toPO(Drive drive) { return driveConverter.toPO(drive); }

    @Override
    protected Drive toDomain(DrivePO po) { return driveConverter.toDomain(po); }

    @Override
    protected Long toDatabaseId(DriveId driveId) { return driveId.value(); }

    @Override
    public List<Drive> listIdle() {
        LambdaQueryWrapper<DrivePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DrivePO::getStatus, DriveStatus.IDLE.name());
        return driveService.list(wrapper).stream().map(driveConverter::toDomain).toList();
    }

}
