package org.dxy.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.CreateTaskUseCase;
import org.dxy.application.port.in.command.StartBurnUseCase;
import org.dxy.application.port.out.TaskRecordPort;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.device.CreateTaskRequest;
import org.dxy.type.dto.device.CreateTaskResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreateTaskUseCaseImpl implements CreateTaskUseCase {

    private final IdGenerator idGenerator;
    private final TaskRecordPort taskRecordPort;
    private final StartBurnUseCase startBurnUseCase;

    @Transactional
    @Override
    public CreateTaskResult execute(CreateTaskRequest request) {
        TaskType taskType = TaskType.valueOf(request.getTaskType().toUpperCase());
        TaskId taskId = TaskId.of(idGenerator.generateId());

        taskRecordPort.saveTaskRecord(taskId, taskType, "NEW");

        if (taskType == TaskType.BURN || taskType == TaskType.MIGRATE || taskType == TaskType.CLEANUP) {
            log.info("启动烧录流程: taskId={}, type={}", taskId.value(), taskType);
            startBurnUseCase.execute();
        }

        log.info("创建任务: taskId={}, type={}", taskId.value(), taskType);
        return CreateTaskResult.builder()
                .taskId(taskId.value())
                .taskType(taskType.name())
                .status("NEW")
                .build();
    }
}
