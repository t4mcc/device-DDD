package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.type.po.DiscPO;

import java.util.List;

public interface DiscService extends IService<DiscPO> {

    List<DiscPO> findAvailableDiscIds();

    boolean claimIf(Long id, String expectedStatus, String targetStatus);
}
