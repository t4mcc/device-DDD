package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.api.po.ResourcePO;
import org.dxy.type.constant.ResourceStatus;
import org.dxy.type.constant.ResourceType;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.port.repository.ResourceRepository;
import org.dxy.infrastructure.converter.ResourceConverter;
import org.dxy.infrastructure.dao.service.ResourceService;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @description 数据库实现的资源仓储
 * @author dxy
 * @createTime 2026/1/28 23:06
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ResourceRepositoryImpl implements ResourceRepository {
    
    private final ResourceService resourceService;

    @Override
    public int countIdle(ResourceType type) {
        LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ResourcePO::getResourceType, type.name())
                   .eq(ResourcePO::getStatus, ResourceStatus.IDLE.name());
        
        return Math.toIntExact(resourceService.count(queryWrapper));
    }

    @Override
    public List<DeviceResourceAggregate> findIdle(ResourceType type, int limit) {
        LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ResourcePO::getResourceType, type.name())
                   .eq(ResourcePO::getStatus, ResourceStatus.IDLE.name())
                   .last("LIMIT " + limit);
        
        List<ResourcePO> resourcePOs = resourceService.list(queryWrapper);
        return resourcePOs.stream()
                .map(ResourceConverter.INSTANCE::toResource)
                .collect(Collectors.toList());
    }

    @Override
    public boolean save(DeviceResourceAggregate deviceResourceAggregate) {
        try {
            ResourcePO resourcePO = ResourceConverter.INSTANCE.toResourcePO(deviceResourceAggregate);
            
//            if (resourcePO.getId() == null) {
//                return resourceService.save(resourcePO);
//            } else {
//                return resourceService.updateById(resourcePO);
//            }
            return resourceService.save(resourcePO);
        } catch (Exception e) {
            log.error("保存资源失败: {}", deviceResourceAggregate.getId() != null ? deviceResourceAggregate.getId().getValue() : "null", e);
            return false;
        }
    }

    @Override
    public boolean saveAll(List<DeviceResourceAggregate> deviceResourceAggregates) {
        try {
            List<ResourcePO> resourcePOs = deviceResourceAggregates.stream()
                    .map(ResourceConverter.INSTANCE::toResourcePO)
                    .collect(Collectors.toList());
            
            return resourceService.saveOrUpdateBatch(resourcePOs);
        } catch (Exception e) {
            log.error("批量保存资源失败", e);
            return false;
        }
    }

    @Override
    public DeviceResourceAggregate findOneIdle(ResourceType resourceType) {
        LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(ResourcePO::getResourceType, resourceType.name())
                   .eq(ResourcePO::getStatus, ResourceStatus.IDLE.name())
                   .last("LIMIT 1");
        
        ResourcePO resourcePO = resourceService.getOne(queryWrapper);
        return ResourceConverter.INSTANCE.toResource(resourcePO);
    }

    @Override
    public DeviceResourceAggregate findById(ResourceId resourceId) {
        ResourcePO resourcePO = resourceService.getById(resourceId.getValue());
        return ResourceConverter.INSTANCE.toResource(resourcePO);
    }

    @Override
    public boolean delete(DeviceResourceAggregate deviceResourceAggregate) {
        try {
            return resourceService.removeById(deviceResourceAggregate.getId().getValue());
        } catch (Exception e) {
            log.error("删除资源失败: {}", deviceResourceAggregate.getId().getValue(), e);
            return false;
        }
    }
}
