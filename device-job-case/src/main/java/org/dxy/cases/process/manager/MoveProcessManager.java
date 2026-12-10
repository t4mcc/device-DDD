package org.dxy.cases.process.manager;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.executor.MoveProcessExecutor;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.cases.support.TaskDeviceResolver;
import org.dxy.cases.support.TransactionRunner;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.MoveTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveResult;
import org.springframework.stereotype.Component;

/**
 * MOVE 流程管理器：解析源/目标、持久化移盘流程、执行硬件并收敛流程与任务终态。
 * <p>失败直接收敛为任务失败，不做自动重试。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveProcessManager implements DeviceResultHandler {

    private final TaskDeviceResolver deviceResolver;
    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final ProcessRepository processRepository;
    private final IdGenerator idGenerator;
    private final MoveProcessExecutor moveProcessExecutor;
    private final TaskTerminationPolicy terminationPolicy;
    private final TransactionRunner transactionRunner;
    private final EventBus eventBus;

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
        DeviceId deviceId = deviceResolver.resolve(task);
        if (deviceId == null) {
            fail(task, spec, "MOVE_REQUEST_INVALID", "缺少设备标识");
            return;
        }
        Disc disc = discRepository.getById(spec.discId());
        if (disc == null) {
            fail(task, spec, "DISC_NOT_FOUND", "光盘不存在: " + spec.discId().value());
            return;
        }
        DiscLocation source = disc.getCurrentLocation();
        if (!isStorage(source)) {
            fail(task, spec, "DISC_LOCATION_UNKNOWN", "光盘不在可移盘位置: " + source);
            return;
        }
        DiscLocation target = toLocation(spec.target());
        if (source.equals(target)) {
            complete(task);
            return;
        }

        Process process = Process.create(ProcessId.builder().value(idGenerator.generateId()).build(),
                task.getTaskId(), new MoveProcessSpec(spec.discId(), deviceId, source, target));
        processRepository.save(process);

        DiscMoveResult result;
        try {
            result = moveProcessExecutor.execute(task, process);
        } catch (RuntimeException e) {
            log.error("[移盘流程] 执行异常 | taskId={}", task.getTaskId().value(), e);
            failProcess(process);
            fail(task, spec, "MOVE_FAILED", messageOf(e));
            return;
        }

        if (result.success()) {
            transactionRunner.run(() -> {
                process.complete();
                processRepository.save(process);
                task.complete("SUCCESS");
                taskRepository.update(task);
            });
            postTaskEvents(task);
            return;
        }
        failProcess(process);
        fail(task, spec, result.errorCode(), result.message());
    }

    private void complete(Task task) {
        transactionRunner.run(() -> {
            task.complete("SUCCESS");
            taskRepository.update(task);
        });
        postTaskEvents(task);
    }

    private void failProcess(Process process) {
        transactionRunner.run(() -> {
            process.fail();
            processRepository.save(process);
        });
    }

    private void fail(Task task, MoveSpec spec, String errorCode, String message) {
        terminationPolicy.onFailure(task.getTaskId(), targetDriveOf(spec),
                errorCode != null ? errorCode : "MOVE_FAILED",
                message != null && !message.isBlank() ? message : "移盘失败");
    }

    private DriveId targetDriveOf(MoveSpec spec) {
        return spec.target() instanceof MoveTarget.ToDrive toDrive ? toDrive.driveId() : null;
    }

    private DiscLocation toLocation(MoveTarget target) {
        if (target instanceof MoveTarget.ToSlot toSlot) {
            return new DiscLocation.InMagazineSlot(toSlot.magazineId(), toSlot.slotIndex());
        }
        if (target instanceof MoveTarget.ToDrive toDrive) {
            return new DiscLocation.InDrive(toDrive.driveId());
        }
        throw new IllegalArgumentException("不支持的移盘目标: " + target);
    }

    private boolean isStorage(DiscLocation location) {
        return location instanceof DiscLocation.InMagazineSlot || location instanceof DiscLocation.InDrive;
    }

    private String messageOf(RuntimeException e) {
        return e.getMessage() != null && !e.getMessage().isBlank() ? e.getMessage() : "移盘执行异常";
    }

    private void postTaskEvents(Task task) {
        task.pullEvents().forEach(eventBus::post);
    }
}
