package org.dxy.domain.factory;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.resource.RegisterResourceCommand;
import org.dxy.domain.model.aggregate.DeviceResourceAggregate;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.ResourceRequirement;
import org.dxy.domain.policy.TaskResourceRequirementPolicy;
import org.dxy.domain.port.IdGenerator;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;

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
        ResourceId resourceId = ResourceId.of(idGenerator.generate());

        return DeviceResourceAggregate.register(resourceId, command);
    }

}
