package org.dxy.domain.port;

import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.aggregate.Resource;
import org.dxy.domain.model.vo.ResourceId;

import java.util.List;

public interface ResourceRepository {
    int countIdle(ResourceType type);

    List<Resource> findIdle(ResourceType type, int limit);

    void save(Resource resource);

    void saveAll(List<Resource> resources);

    Resource findOneIdle(ResourceType resourceType);

    Resource findById(ResourceId resourceId);
}
