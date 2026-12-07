package org.dxy.cases.process.manager;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.burn.BurnMoveProcess;
import org.dxy.cases.process.burn.BurnProcess;
import org.dxy.cases.process.burn.BurnReturnProcess;
import org.dxy.cases.process.burn.BurnStartProcess;
import org.dxy.cases.process.burn.BurnTaskFinalizer;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.BurnProcessSpec;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * BURN 流程管理器：只在启动时接收 Task，后续阶段只传任务标识/资源。
 */
@Component
@RequiredArgsConstructor
public class BurnProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRepository processRepository;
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

    public void start(Task task) {
        if (task == null || !(task.getSpec() instanceof BurnSpec spec)) {
            return;
        }
        Process process = Process.create(ProcessId.builder().value(idGenerator.generateId()).build(),
                task.getTaskId(),
                new BurnProcessSpec(spec.discId(), spec.driveId(), spec.logicalDiscId()));
        processRepository.save(process);
        try {
            startProcess.start(task);
            check(task);
            moveProcess.loadToDrive(task);
            check(task);
            burnProcess.execute(task);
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
