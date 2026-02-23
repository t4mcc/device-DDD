package org.dxy.infrastructure.persistent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.api.po.ResourcePO;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.constant.ResourceType;
import org.dxy.infrastructure.persistent.mapper.ResourceMapper;
import org.dxy.infrastructure.persistent.service.ResourceService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/28 22:57
 */
@Service
public class ResourceServiceImpl extends ServiceImpl<ResourceMapper, ResourcePO> implements ResourceService {

    @Override
    public Map<String, Long> countByStatus() {
        Map<String, Long> result = new HashMap<>();

        for (ResourceStatus status : ResourceStatus.values()) {
            LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ResourcePO::getStatus, status.name());
            long count = this.count(queryWrapper);
            result.put(status.name(), count);
        }

        return result;
    }

    @Override
    public Map<String, Long> countByType() {
        Map<String, Long> result = new HashMap<>();

        for (ResourceType type : ResourceType.values()) {
            LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(ResourcePO::getResourceType, type.name())
                       .eq(ResourcePO::getStatus, ResourceStatus.IDLE.name());
            long count = this.count(queryWrapper);
            result.put(type.name(), count);
        }
        return result;
    }

    @Override
    public void clearAll() {
        this.remove(new LambdaQueryWrapper<>());
    }
}
