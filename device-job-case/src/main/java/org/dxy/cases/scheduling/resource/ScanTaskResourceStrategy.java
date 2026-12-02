package org.dxy.cases.scheduling.resource;

import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
public class ScanTaskResourceStrategy implements TaskResourceStrategy {

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.SCAN;
    }
}
