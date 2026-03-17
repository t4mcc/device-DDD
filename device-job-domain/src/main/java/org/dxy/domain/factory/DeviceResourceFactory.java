package org.dxy.domain.factory;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.resource.RegisterResourceCommand;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/2 22:26
 */
@Component
@RequiredArgsConstructor
public class DeviceResourceFactory {

    private final IdGenerator idGenerator;


    public DeviceResourceAggregate build(RegisterResourceCommand command) {
        ResourceId resourceId = ResourceId.of(idGenerator.generateId());

        return DeviceResourceAggregate.register(resourceId, command);
    }

}
