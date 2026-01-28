package org.dxy.infrastructure.converter;

import org.dxy.api.po.ResourcePO;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.aggregate.Resource;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @description 资源转换器
 * @author dxy
 * @createTime 2026/1/28 23:04
 */
public class ResourceConverter {

    public static ResourcePO toResourcePO(Resource resource) {
        if (resource == null) {
            return null;
        }
        
        return ResourcePO.builder()
                .id(resource.getId() != null ? resource.getId().getValue() : null)
//                .resourceCode(resource.getResourceCode())
                .resourceType(resource.getResourceType().name())
                .status(resource.getStatus().name())
                .currentTaskId(resource.getCurrentTaskId() != null ? resource.getCurrentTaskId().getValue() : null)
                .build();
    }

    public static Resource toResource(ResourcePO resourcePO) {
        if (resourcePO == null) {
            return null;
        }

        Resource resource = Resource.builder()
                .id(ResourceId.of(resourcePO.getId()))
                .resourceCode(resourcePO.getResourceCode())
                .resourceType(ResourceType.valueOf(resourcePO.getResourceType()))
                .status(ResourceStatus.valueOf(resourcePO.getStatus()))
                .build();
        
        if (resourcePO.getCurrentTaskId() != null) {
            resource.setCurrentTaskId(TaskId.of(resourcePO.getCurrentTaskId()));
        }
        
        return resource;
    }
}