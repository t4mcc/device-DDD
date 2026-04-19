package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.type.po.DomainEventPO;

/**
 * @description 事件服务接口
 * @author dxy
 * @createTime 2026/1/28 23:02
 */
public interface EventService extends IService<DomainEventPO> {
    void clearAll();
}