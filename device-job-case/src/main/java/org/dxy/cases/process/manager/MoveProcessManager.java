package org.dxy.cases.process.manager;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.executor.MoveProcessExecutor;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.cases.support.TaskDeviceResolver;
import org.springframework.stereotype.Component;

/**
 * MOVE 流程管理器：只在启动时接收 Task。
 */
@Component
@RequiredArgsConstructor
public class MoveProcessManager implements DeviceResultHandler {
    private final TaskDeviceResolver deviceResolver;

    private final TaskRepository taskRepository;
    private final ProcessRepository processRepository;
    private final IdGenerator idGenerator;
    private final MoveProcessExecutor moveProcessExecutor;

    @Override
    public ProcessType processType() {
        return ProcessType.MOVE;
    }

    public void start(Task task) {
        if (task == null || !(task.getSpec() instanceof MoveSpec spec)) {
            return;
        }
        if (processRepository.existsByTaskId(task.getTaskId(), ProcessType.MOVE)) {
            return;
        }
        Process process = Process.create(ProcessId.builder().value(idGenerator.generateId()).build(),
                task.getTaskId(),
                new MoveProcessSpec(spec.discId(), deviceResolver.resolve(task), null, null));
        processRepository.save(process);
        moveProcessExecutor.execute(task);
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest == null || latest.getStatus() == TaskStatus.SUCCESS) {
            process.complete();
        } else if (latest.getStatus() == TaskStatus.FAILED || latest.getStatus() == TaskStatus.CANCELLED) {
            process.fail();
        } else {
            process.markUnknown();
        }
        processRepository.save(process);
    }
}
