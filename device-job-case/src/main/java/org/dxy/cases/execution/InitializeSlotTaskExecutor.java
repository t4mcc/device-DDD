package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.device.DeviceActionTaskHandler;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

/**
 * 初始化盘匣槽位任务执行。
 */
@Component
@RequiredArgsConstructor
public class InitializeSlotTaskExecutor implements TaskExecutor {

    private final DeviceActionTaskHandler deviceActionTaskHandler;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.INITIALIZE_SLOT;
    }

    @Override
    public void execute(Task task) {
        deviceActionTaskHandler.handle(task.getTaskId());
    }
}
