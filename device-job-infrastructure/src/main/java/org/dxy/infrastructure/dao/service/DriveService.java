package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;

import java.util.List;

public interface DriveService extends IService<DrivePO> {
    List<DrivePO> findIdleDrives();
}
