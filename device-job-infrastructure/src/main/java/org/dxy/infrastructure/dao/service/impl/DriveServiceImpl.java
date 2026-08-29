package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.po.DrivePO;
import org.dxy.infrastructure.dao.mapper.DriveMapper;
import org.dxy.infrastructure.dao.service.DriveService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DriveServiceImpl extends ServiceImpl<DriveMapper, DrivePO> implements DriveService {

    @Override
    public List<DrivePO> findIdleDrives() {
        LambdaQueryWrapper<DrivePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DrivePO::getStatus, DriveStatus.IDLE.name());
        return this.list(wrapper);
    }

    @Override
    public boolean claimIf(Long id, String expectedStatus, String targetStatus) {
        LambdaUpdateWrapper<DrivePO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(DrivePO::getId, id)
                .eq(DrivePO::getStatus, expectedStatus)
                .set(DrivePO::getStatus, targetStatus);
        return this.update(wrapper);
    }
}
