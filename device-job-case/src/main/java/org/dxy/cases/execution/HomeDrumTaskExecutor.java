package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.HomeDrumUseCase;
import org.dxy.domain.command.device.HomeDrumCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HomeDrumTaskExecutor implements TaskExecutor {

    private final HomeDrumUseCase useCase;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.HOME_DRUM;
    }

    @Override
    public void execute(Task task) {
        DeviceResult result = useCase.execute(HomeDrumCommand.builder()
                .taskId(task.getTaskId())
                .deviceId(task.getDeviceId()).build());
        TaskExecutorSupport.finish(task, result);
    }
}
