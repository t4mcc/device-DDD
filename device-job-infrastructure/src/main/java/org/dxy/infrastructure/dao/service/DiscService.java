package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.type.po.DiscPo;
import java.util.List;

public interface DiscService extends IService<DiscPo> {
    List<DiscPo> findAvailableDiscIds();
}
