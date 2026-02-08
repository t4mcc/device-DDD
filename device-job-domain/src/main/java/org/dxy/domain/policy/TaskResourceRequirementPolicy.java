package org.dxy.domain.policy;

import org.dxy.domain.constant.TaskType;
import org.dxy.domain.model.vo.ResourceRequirement;

import java.util.List;

public interface TaskResourceRequirementPolicy {
    /**
     * 根据任务类型，生成默认的资源需求
     */
    List<ResourceRequirement> requirementsFor(TaskType taskType);
}
