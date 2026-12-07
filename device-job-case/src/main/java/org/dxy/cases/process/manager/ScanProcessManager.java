package org.dxy.cases.process.manager;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.cases.process.scan.ScanMoveProcess;
import org.dxy.cases.process.scan.ScanProcess;
import org.dxy.cases.process.scan.ScanReturnProcess;
import org.dxy.cases.process.scan.ScanStartProcess;
import org.dxy.cases.process.scan.ScanTaskFinalizer;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.aggregate.process.spec.ScanProcessSpec;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * SCAN 流程管理器：只在启动时接收 Task。
 */
@Component
@RequiredArgsConstructor
public class ScanProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRepository processRepository;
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

    public void start(Task task) {
        if (task == null || !(task.getSpec() instanceof ScanSpec spec)) {
            return;
        }
        Process process = Process.create(ProcessId.builder().value(idGenerator.generateId()).build(),
                task.getTaskId(), new ScanProcessSpec(spec.discId(), spec.driveId()));
        processRepository.save(process);
        try {
            startProcess.start(task);
            check(task);
            moveProcess.loadToDrive(task);
            check(task);
            scanProcess.execute(task);
            check(task);
            returnProcess.returnHome(task);
            check(task);
            finalizer.complete(task, process);
        } catch (RuntimeException ex) {
            finalizer.fail(task, process, spec.driveId(), ex);
        }
    }

    private void check(Task task) {
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest == null || latest.getStatus() != TaskStatus.RUNNING) {
            throw new IllegalStateException("任务已终止");
        }
    }
}
