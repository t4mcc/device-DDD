package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.ClearRobotFaultUseCase;
import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClearRobotFaultTaskExecutor implements TaskExecutor {
    private final TaskDeviceResolver deviceResolver;

    private final ClearRobotFaultUseCase useCase;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.CLEAR_ROBOT_FAULT;
    }

    @Override
    public void execute(Task task) {
        DeviceResult result = useCase.execute(ClearRobotFaultCommand.builder().deviceId(deviceResolver.resolve(task)).build());
        TaskExecutorSupport.finish(task, result);
    }
}
