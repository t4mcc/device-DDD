package org.dxy.domain.port.repository;

import org.dxy.type.constant.ResourceType;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.vo.id.ResourceId;

import java.util.List;

public interface ResourceRepository {
    int countIdle(ResourceType type);

    List<DeviceResourceAggregate> findIdle(ResourceType type, int limit);

    boolean save(DeviceResourceAggregate deviceResourceAggregate);

    boolean saveAll(List<DeviceResourceAggregate> deviceResourceAggregates);

    DeviceResourceAggregate findOneIdle(ResourceType resourceType);

    DeviceResourceAggregate findById(ResourceId resourceId);

    boolean delete(DeviceResourceAggregate deviceResourceAggregate);
}
