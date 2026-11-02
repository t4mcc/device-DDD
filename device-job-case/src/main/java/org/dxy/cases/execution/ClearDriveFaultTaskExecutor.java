package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.ClearDriveFaultUseCase;
import org.dxy.domain.command.drive.ClearDriveFaultCommand;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.ClearDriveFaultSpec;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClearDriveFaultTaskExecutor implements TaskExecutor {

    private final ClearDriveFaultUseCase useCase;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.CLEAR_DRIVE_FAULT;
    }

    @Override
    public void execute(Task task) {
        ClearDriveFaultSpec spec = (ClearDriveFaultSpec) task.getSpec();
        DeviceResult result = useCase.execute(ClearDriveFaultCommand.builder().driveId(spec.driveId()).build());
        TaskExecutorSupport.finish(task, result);
    }
}
