package org.dxy.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.TaskReadModelPort;
import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskReadSyncService {

    private final TaskReadModelPort readModelPort;

    public void onProcessCreated(TaskId taskId, String taskType) {
        readModelPort.saveCreated(taskId, taskType);
    }

    public void onResourcesAllocated(TaskId taskId, ResourceAllocation allocation, String taskType) {
        readModelPort.saveResourcesAllocated(taskId, allocation, taskType);
    }

    public void onMovingCompleted(TaskId taskId) {
        readModelPort.saveMovingCompleted(taskId);
    }

    public void onBurnStarted(TaskId taskId, String taskType) {
        readModelPort.saveBurnStarted(taskId, taskType);
    }

    public void onBurnCompleted(TaskId taskId) {
        readModelPort.saveBurnCompleted(taskId);
    }

    public void onReturnCompleted(TaskId taskId, String taskType) {
        readModelPort.saveReturnCompleted(taskId, taskType);
    }

    public void onProcessCompleted(TaskId taskId) {
        readModelPort.updateGroupStatus(taskId, "COMPLETED");
    }

    public void onProcessFailed(TaskId taskId) {
        readModelPort.updateGroupStatus(taskId, "FAILED");
    }
}
