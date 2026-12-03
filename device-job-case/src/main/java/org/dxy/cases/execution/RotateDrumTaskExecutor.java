package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.RotateDrumUseCase;
import org.dxy.domain.command.device.RotateDrumCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.RotateDrumSpec;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RotateDrumTaskExecutor implements TaskExecutor {
    private final TaskDeviceResolver deviceResolver;

    private final RotateDrumUseCase useCase;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.ROTATE_DRUM;
    }

    @Override
    public void execute(Task task) {
        RotateDrumSpec spec = (RotateDrumSpec) task.getSpec();
        DeviceResult result = useCase.execute(RotateDrumCommand.builder()
                .taskId(task.getTaskId())
                .deviceId(deviceResolver.resolve(task))
                .targetColumn(spec.targetColumn())
                .build());
        TaskExecutorSupport.finish(task, result);
    }
}
