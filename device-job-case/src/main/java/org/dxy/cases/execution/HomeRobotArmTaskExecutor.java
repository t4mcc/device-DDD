package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.HomeRobotArmUseCase;
import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HomeRobotArmTaskExecutor implements TaskExecutor {
    private final TaskDeviceResolver deviceResolver;

    private final HomeRobotArmUseCase useCase;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.HOME_ROBOT_ARM;
    }

    @Override
    public void execute(Task task) {
        DeviceResult result = useCase.execute(HomeRobotArmCommand.builder().deviceId(deviceResolver.resolve(task)).build());
        TaskExecutorSupport.finish(task, result);
    }
}
