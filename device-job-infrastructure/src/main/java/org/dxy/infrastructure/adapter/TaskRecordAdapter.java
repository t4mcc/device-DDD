package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.out.TaskRecordPort;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskRecordAdapter implements TaskRecordPort {

    private final TaskService taskService;

    @Override
    public TaskPO saveTaskRecord(TaskId taskId, TaskType taskType, String status) {
        TaskPO po = TaskPO.builder()
                .id(taskId.value())
                .taskName(taskType.name() + "-" + taskId.value())
                .taskType(taskType.name())
                .status(status)
                .build();
        taskService.save(po);
        log.info("[TaskRecord] 任务记录创建 | id={}, type={}, status={}", taskId.value(), taskType, status);
        return po;
    }

    @Override
    public void updateStatus(TaskId taskId, String status) {
        updateStatus(taskId, status, null, null);
    }

    @Override
    public void updateStatus(TaskId taskId, String status, String errorCode, String errorMessage) {
        TaskPO po = new TaskPO();
        po.setId(taskId.value());
        po.setStatus(status);
        po.setErrorCode(errorCode);
        po.setErrorMessage(errorMessage);
        taskService.updateById(po);
        log.info("[TaskRecord] 任务记录更新 | id={}, status={}", taskId.value(), status);
    }
}
