package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.cases.port.out.TaskRecordPort;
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

    @Transactional
    @Override
    public CreateTaskResult execute(CreateTaskRequest request) {
        TaskType taskType = TaskType.valueOf(request.getTaskType().toUpperCase());
        TaskId taskId = TaskId.builder().value(idGenerator.generateId()).build();

        taskRecordPort.saveTaskRecord(taskId, taskType, "NEW");

        log.info("[Task] task created | taskId={}, type={}", taskId.value(), taskType);
        return CreateTaskResult.builder()
                .taskId(taskId.value())
                .taskType(taskType.name())
                .status("NEW")
                .build();
    }
}
