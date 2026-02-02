package org.dxy.infrastructure.converter;

import org.dxy.api.po.ResourcePO;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 资源转换器
 * @author dxy
 * @createTime 2026/1/28 23:04
 */
public class ResourceConverter {

    public static ResourcePO toResourcePO(DeviceResourceAggregate deviceResourceAggregate) {
        if (deviceResourceAggregate == null) {
            return null;
        }
        
        return ResourcePO.builder()
                .id(deviceResourceAggregate.getId() != null ? deviceResourceAggregate.getId().getValue() : null)
//                .resourceCode(resource.getResourceCode())
                .resourceType(deviceResourceAggregate.getResourceType().name())
                .status(deviceResourceAggregate.getStatus().name())
                .currentTaskId(deviceResourceAggregate.getCurrentTaskId() != null ? deviceResourceAggregate.getCurrentTaskId().getValue() : null)
                .build();
    }

    public static DeviceResourceAggregate toResource(ResourcePO resourcePO) {
        if (resourcePO == null) {
            return null;
        }

        DeviceResourceAggregate deviceResourceAggregate = DeviceResourceAggregate.builder()
                .id(ResourceId.of(resourcePO.getId()))
                .resourceCode(resourcePO.getResourceCode())
                .resourceType(ResourceType.valueOf(resourcePO.getResourceType()))
                .status(ResourceStatus.valueOf(resourcePO.getStatus()))
                .build();
        
        if (resourcePO.getCurrentTaskId() != null) {
            deviceResourceAggregate.setCurrentTaskId(TaskId.of(resourcePO.getCurrentTaskId()));
        }
        
        return deviceResourceAggregate;
    }
}