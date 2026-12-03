package org.dxy.cases.process.manager;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.cases.process.burn.BurnMoveProcess;
import org.dxy.cases.process.burn.BurnProcess;
import org.dxy.cases.process.burn.BurnReturnProcess;
import org.dxy.cases.process.burn.BurnStartProcess;
import org.dxy.cases.process.burn.BurnTaskFinalizer;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Burn;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.domain.model.vo.ProcessType;
import org.springframework.stereotype.Component;

/**
 * BURN 流程管理器：编排刻录启动、移盘、结果、归还和任务终结阶段。
 */
@Component
@RequiredArgsConstructor
public class BurnProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRecordRepository processRecordRepository;
    private final IdGenerator idGenerator;
    private final BurnStartProcess startProcess;
    private final BurnMoveProcess moveProcess;
    private final BurnProcess burnProcess;
    private final BurnReturnProcess returnProcess;
    private final BurnTaskFinalizer finalizer;

    @Override
    public ProcessType processType() {
        return ProcessType.BURN;
    }

    public void start(ProcessStartContext start) {
        Task task = taskRepository.getById(start.getTaskId());
        if (task == null) {
            return;
        }
        Burn process = Burn.create(BurnId.builder().value(idGenerator.generateId()).build(), task.getTaskId(),
                start.getDiscId(), start.getDriveId(), start.getLogicalDiscId());
        processRecordRepository.save(process);
        ProcessContext context = ProcessContext.of(start);
        ProcessGuard guard = () -> {
            Task latest = taskRepository.getById(task.getTaskId());
            if (latest == null || latest.getStatus() != org.dxy.domain.model.vo.TaskStatus.RUNNING) {
                throw new IllegalStateException("任务已终止");
            }
        };
        try {
            startProcess.start(context, guard);
            moveProcess.loadToDrive(context, guard);
            burnProcess.execute(context, guard);
            returnProcess.returnHome(context, guard);
            finalizer.complete(task, process);
        } catch (RuntimeException ex) {
            finalizer.fail(task, process, start, ex);
        }
    }
}
