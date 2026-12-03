package org.dxy.cases.process.manager;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.cases.process.executor.MoveProcessExecutor;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Move;
import org.dxy.domain.model.vo.id.MoveId;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.domain.model.vo.ProcessType;
import org.springframework.stereotype.Component;

/**
 * MOVE 流程管理器：创建 Move 流程记录并委托移盘处理器执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRecordRepository processRecordRepository;
    private final IdGenerator idGenerator;
    private final MoveProcessExecutor moveProcessExecutor;

    @Override
    public ProcessType processType() {
        return ProcessType.MOVE;
    }

    public void start(ProcessStartContext start) {
        Task task = taskRepository.getById(start.getTaskId());
        if (task == null) {
            return;
        }
        if (processRecordRepository.existsByTaskId(task.getTaskId(), org.dxy.domain.model.vo.ProcessType.MOVE)) {
            return;
        }
        Move process = Move.create(MoveId.builder().value(idGenerator.generateId()).build(), task.getTaskId(),
                start.getDiscId(), start.getDeviceId(),
                position(start.getSourceLocation()), position(start.getHomeLocation()));
        processRecordRepository.save(process);
        moveProcessExecutor.execute(task);
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest.getStatus() == TaskStatus.SUCCESS) {
            process.complete();
        } else if (latest.getStatus() == TaskStatus.FAILED || latest.getStatus() == TaskStatus.CANCELLED) {
            process.fail();
        } else {
            process.markUnknown();
        }
        processRecordRepository.save(process);
    }

    private String position(DiscPosition position) {
        return position == null ? null : position.toString();
    }
}
