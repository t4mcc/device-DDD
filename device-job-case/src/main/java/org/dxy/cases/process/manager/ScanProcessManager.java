package org.dxy.cases.process.manager;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.cases.process.scan.ScanMoveProcess;
import org.dxy.cases.process.scan.ScanProcess;
import org.dxy.cases.process.scan.ScanReturnProcess;
import org.dxy.cases.process.scan.ScanStartProcess;
import org.dxy.cases.process.scan.ScanTaskFinalizer;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.domain.model.vo.ProcessType;
import org.springframework.stereotype.Component;

/**
 * SCAN 流程管理器：编排扫描启动、移盘、结果、归还和任务终结阶段。
 */
@Component
@RequiredArgsConstructor
public class ScanProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRecordRepository processRecordRepository;
    private final IdGenerator idGenerator;
    private final ScanStartProcess startProcess;
    private final ScanMoveProcess moveProcess;
    private final ScanProcess scanProcess;
    private final ScanReturnProcess returnProcess;
    private final ScanTaskFinalizer finalizer;

    @Override
    public ProcessType processType() {
        return ProcessType.SCAN;
    }

    public void start(ProcessStartContext start) {
        Task task = taskRepository.getById(start.getTaskId());
        if (task == null) {
            return;
        }
        Scan process = Scan.create(ScanId.builder().value(idGenerator.generateId()).build(), task.getTaskId(),
                start.getDiscId(), start.getDriveId());
        processRecordRepository.save(process);
        ProcessContext context = ProcessContext.of(start);
        ProcessGuard guard = () -> {
            Task latest = taskRepository.getById(task.getTaskId());
            if (latest == null || latest.getStatus() != TaskStatus.RUNNING) {
                throw new IllegalStateException("任务已终止");
            }
        };
        try {
            startProcess.start(context, guard);
            moveProcess.loadToDrive(context, guard);
            scanProcess.execute(context, guard);
            returnProcess.returnHome(context, guard);
            finalizer.complete(task, process);
        } catch (RuntimeException ex) {
            finalizer.fail(task, process, start, ex);
        }
    }
}
