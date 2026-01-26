package org.dxy.infrastructure.adapter;

import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.model.aggregate.Resource;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.port.ResourceRepository;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/26 21:53
 */
public class ResourceRepositoryImpl implements ResourceRepository {

    @Override
    public int countIdle(ResourceType type) {
        return 0;
    }

    @Override
    public List<Resource> findIdle(ResourceType type, int limit) {
        return List.of();
    }

    @Override
    public boolean save(Resource resource) {
        return false;
    }

    @Override
    public boolean saveAll(List<Resource> resources) {
        return false;
    }

    @Override
    public Resource findOneIdle(ResourceType resourceType) {
        return null;
    }

    @Override
    public Resource findById(ResourceId resourceId) {
        return null;
    }

    @Override
    public boolean delete(Resource resource) {
        return false;
    }
}
