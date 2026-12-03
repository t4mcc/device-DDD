package org.dxy.cases.process.scan;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * 扫描任务终结。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScanTaskFinalizer {

    private final TaskRepository taskRepository;
    private final ProcessRecordRepository processRecordRepository;
    private final TaskTerminationPolicy terminationPolicy;
    private final EventBus eventBus;

    public void complete(Task task, Scan process) {
        task.complete("SUCCESS");
        taskRepository.update(task);
        task.pullEvents().forEach(eventBus::post);
        process.complete();
        processRecordRepository.save(process);
    }

    public void fail(Task task, Scan process, ProcessStartContext start, RuntimeException ex) {
        log.error("[SCAN] 流程失败 | taskId={}, processId={}", task.getTaskId().value(), process.getScanId().value(), ex);
        process.fail();
        processRecordRepository.save(process);
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest != null && latest.getStatus() == TaskStatus.RUNNING) {
            terminationPolicy.onFailure(task.getTaskId(), start.getDriveId(),
                    "PROCESS_FAILED", ex.getMessage() != null ? ex.getMessage() : "流程执行失败");
        }
    }
}
