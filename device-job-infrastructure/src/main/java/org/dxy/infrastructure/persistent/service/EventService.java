package org.dxy.infrastructure.persistent.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.api.po.DomainEventPO;

/**
 * @description 事件服务接口
 * @author dxy
 * @createTime 2026/1/28 23:02
 */
public interface EventService extends IService<DomainEventPO> {
    void clearAll();
}