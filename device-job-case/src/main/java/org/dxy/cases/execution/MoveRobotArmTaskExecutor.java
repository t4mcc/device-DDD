package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.MoveRobotArmUseCase;
import org.dxy.domain.command.robot.MoveRobotArmCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.MoveRobotArmSpec;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MoveRobotArmTaskExecutor implements TaskExecutor {

    private final MoveRobotArmUseCase useCase;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.MOVE_ROBOT_ARM;
    }

    @Override
    public void execute(Task task) {
        MoveRobotArmSpec spec = (MoveRobotArmSpec) task.getSpec();
        DeviceResult result = useCase.execute(MoveRobotArmCommand.builder()
                .deviceId(task.getDeviceId())
                .taskId(task.getTaskId())
                .layer(spec.targetLayer())
                .magazineSlot(spec.targetSlot())
                .build());
        TaskExecutorSupport.finish(task, result);
    }
}
