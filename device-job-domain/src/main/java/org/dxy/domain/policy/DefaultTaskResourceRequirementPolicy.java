package org.dxy.domain.policy;

import org.dxy.domain.constant.ResourceType;
import org.dxy.domain.constant.TaskType;
import org.dxy.domain.model.vo.ResourceRequirement;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/5 23:41
 */
@Component
public class DefaultTaskResourceRequirementPolicy
        implements TaskResourceRequirementPolicy {

    @Override
    public List<ResourceRequirement> requirementsFor(TaskType taskType) {

        return switch (taskType) {

            case BURN -> List.of(
                    new ResourceRequirement(ResourceType.DRIVE, 1, false, null),
                    new ResourceRequirement(ResourceType.DISC, 1, true, null),
                    new ResourceRequirement(ResourceType.ROBOT, 1, false, null)
            );

            case MIGRATE_BACK -> List.of(
                    new ResourceRequirement(ResourceType.DRIVE, 1, false, null)
            );

            case COMPOSITE -> List.of(
                    new ResourceRequirement(ResourceType.DRIVE, 1, false, null),
                    new ResourceRequirement(ResourceType.DISC, 1, false, null),
                    new ResourceRequirement(ResourceType.ROBOT, 1, false, null)
            );

            case CLEAN -> List.of(); // 清理任务不占用设备资源
        };
    }
}