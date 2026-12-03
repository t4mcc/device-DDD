package org.dxy.cases.process.manager;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.cases.process.migrate.MigrateProcessActions;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Fetch;
import org.dxy.domain.model.vo.id.FetchId;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.domain.model.vo.ProcessType;
import org.springframework.stereotype.Component;

/**
 * FETCH（回迁）顺序流程管理器。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FetchProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRecordRepository processRecordRepository;
    private final TaskTerminationPolicy terminationPolicy;
    private final IdGenerator idGenerator;
    private final MigrateProcessActions actions;
    private final EventBus eventBus;

    @Override
    public ProcessType processType() {
        return ProcessType.FETCH;
    }

    public void start(ProcessStartContext start) {
        Task task = taskRepository.getById(start.getTaskId());
        if (task == null) {
            return;
        }
        Fetch process = Fetch.create(FetchId.builder().value(idGenerator.generateId()).build(), task.getTaskId(),
                start.getDiscId(), start.getDriveId(), start.getLogicalDiscId());
        processRecordRepository.save(process);
        ProcessContext context = ProcessContext.of(start);
        try {
            actions.bindDisc(context);
            check(task);
            actions.reserveDrive(context);
            check(task);
            if (!start.isDiscAlreadyInDrive()) {
                actions.rotateSource(context);
                check(task);
                actions.openSource(context);
                check(task);
                actions.pickDisc(context);
                check(task);
                actions.closeSource(context);
                check(task);
                actions.carryToDrive(context);
                check(task);
                actions.ejectTrayLoad(context);
                check(task);
                actions.placeToDrive(context);
                check(task);
                actions.retractTrayLoad(context);
                check(task);
            }
            actions.execute(context);
            check(task);
            if (start.getMigrateReturnMode() != MigrateReturnMode.KEEP_DISC) {
                actions.ejectTrayReturn(context);
                check(task);
                actions.pickFromDrive(context);
                check(task);
                actions.retractTrayReturn(context);
                check(task);
                actions.rotateHome(context);
                check(task);
                actions.openHome(context);
                check(task);
                actions.carryHome(context);
                check(task);
                actions.placeHome(context);
                check(task);
                actions.closeHome(context);
                check(task);
            }
            task.complete("SUCCESS");
            taskRepository.update(task);
            flush(task);
            process.complete();
            processRecordRepository.save(process);
        } catch (RuntimeException ex) {
            failProcess(task, process, start, ex);
        }
    }

    private void check(Task task) {
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest.getStatus() != TaskStatus.RUNNING) {
            throw new ProcessAbortedException("任务已终止: " + latest.getStatus());
        }
    }

    private void failProcess(Task task, Fetch process, ProcessStartContext start, RuntimeException ex) {
        log.error("[FETCH] 流程失败 | taskId={}, processId={}", task.getTaskId().value(), process.getFetchId().value(), ex);
        process.fail();
        processRecordRepository.save(process);
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest.getStatus() == TaskStatus.RUNNING) {
            terminationPolicy.onFailure(task.getTaskId(), start.getDriveId(),
                    "PROCESS_FAILED", ex.getMessage() != null ? ex.getMessage() : "流程执行失败");
        }
    }

    private void flush(Task task) {
        task.pullEvents().forEach(eventBus::post);
    }

    private static class ProcessAbortedException extends RuntimeException {
        private ProcessAbortedException(String message) {
            super(message);
        }
    }
}
