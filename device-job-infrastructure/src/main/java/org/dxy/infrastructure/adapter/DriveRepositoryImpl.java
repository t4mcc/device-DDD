package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.dao.mapper.DriveMapper;
import org.dxy.type.po.DrivePO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 仓储实现：光驱聚合
 */
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl implements DriveRepository {

    private final DriveMapper driveMapper;
    private final DriveConverter driveConverter;

    @Override
    public Drive getById(DriveId driveId) {
        DrivePO po = driveMapper.selectById(driveId.value());
        return po == null ? null : driveConverter.toDomain(po);
    }

    @Override
    public void save(Drive drive) {
        DrivePO po = driveConverter.toPO(drive);
        if (driveMapper.selectById(po.getId()) == null) {
            driveMapper.insert(po);
        } else {
            driveMapper.updateById(po);
        }
    }

    @Override
    public List<Drive> listIdle() {
        QueryWrapper<DrivePO> wrapper = new QueryWrapper<>();
        wrapper.eq("status", "IDLE");
        return driveMapper.selectList(wrapper).stream().map(driveConverter::toDomain).toList();
    }
}
