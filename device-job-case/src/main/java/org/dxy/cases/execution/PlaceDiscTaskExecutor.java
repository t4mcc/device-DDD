package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.device.DeviceActionTaskHandler;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlaceDiscTaskExecutor implements TaskExecutor {

    private final DeviceActionTaskHandler deviceActionTaskHandler;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.PLACE_DISC;
    }

    @Override
    public void execute(Task task) {
        deviceActionTaskHandler.handle(task.getTaskId());
    }
}