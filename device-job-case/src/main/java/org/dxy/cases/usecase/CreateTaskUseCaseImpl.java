package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.creation.TaskCreationStrategy;
import org.dxy.cases.creation.TaskCreationStrategyRegistry;
import org.dxy.cases.port.in.command.CreateTaskUseCase;
import org.dxy.cases.port.out.TaskFailureRepository;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.port.TaskCodeGenerator;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.type.dto.device.TaskResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * 创建任务：所有任务类型共用同一个入口。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CreateTaskUseCaseImpl implements CreateTaskUseCase {

    private final TaskRepository taskRepository;
    private final DeviceRepository deviceRepository;
    private final DriveRepository driveRepository;
    private final DiscRepository discRepository;
    private final LogicalDiscRepository logicalDiscRepository;
    private final MagazineRepository magazineRepository;
    private final FileRepository fileRepository;
    private final IdGenerator idGenerator;
    private final TaskCreationStrategyRegistry strategyRegistry;
    private final TaskResourceResolver taskResourceResolver;
    private final TaskCodeGenerator taskCodeGenerator;
    private final EventBus eventBus;
    private final TaskFailureRepository taskFailureRepository;

    @Override
    @Transactional
    public TaskResult create(CreateTaskCommand command) {
        if (command.taskType() == null) {
            throw new IllegalArgumentException("任务类型不能为空");
        }
        log.info("[创建任务] 请求 | 任务类型={}, 设备ID={}, 光盘ID={}, 光驱ID={}",
                command.taskType(), command.deviceId(), command.discId(), command.driveId());
        DeviceId hostDeviceId = resolveHostDeviceId(command);
        Device device = deviceRepository.getById(hostDeviceId);
        if (device == null || !device.canDispatch()) {
            throw new DomainException("设备未激活，不能下发任务");
        }
        TaskId taskId = TaskId.builder().value(idGenerator.generateId()).build();
        CreateTaskCommand resolved = taskResourceResolver.resolve(command, device);
        TaskCreationStrategy strategy = strategyRegistry.get(resolved.taskType());
        Task task = strategy.create(taskId, resolved);
        task.assignTaskCode(taskCodeGenerator.generate());
        taskRepository.save(task);
        publishAfterCommit(task);
        Task finished = taskRepository.getById(task.getTaskId());
        if (finished == null) {
            finished = task;
        }
        log.info("[创建任务] 完成 | 任务ID={}, 任务类型={}, 状态={}",
                task.getTaskId().value(), task.getTaskType(), finished.getStatus());
        return toResult(finished);
    }

    private void publishAfterCommit(Task task) {
        List<DomainEvent> events = new ArrayList<>(task.pullEvents());
        if (events.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.forEach(eventBus::post);
                }
            });
        } else {
            events.forEach(eventBus::post);
        }
    }
    private TaskResult toResult(Task task) {
        TaskFailureRepository.TaskFailure failure = taskFailureRepository.getOneByTaskId(task.getTaskId()).orElse(null);
        return TaskResult.builder()
                .taskId(task.getTaskId().value())
                .taskCode(task.getTaskCode() != null ? task.getTaskCode().value() : null)
                .taskType(task.getTaskType().name())
                .status(task.getStatus().name())
                .errorCode(failure != null ? failure.errorCode() : null)
                .errorReason(failure != null ? failure.errorReason() : null)
                .build();
    }

    private DeviceId resolveHostDeviceId(CreateTaskCommand command) {
        if (command.deviceId() != null) {
            return command.deviceId();
        }
        if (command.driveId() == null) {
            if (command.taskType() == TaskType.CLEAN) {
                return resolveHostDeviceIdForClean(command);
            }
            if (command.taskType() == TaskType.MOVE && command.discId() != null) {
                Disc disc = discRepository.getById(command.discId());
                if (disc == null || disc.getDeviceId() == null) {
                    throw new IllegalArgumentException("光盘不存在或未绑定设备: " + command.discId().value());
                }
                return disc.getDeviceId();
            }
            if (command.magazineId() != null) {
                Magazine magazine = magazineRepository.getById(command.magazineId());
                if (magazine == null || magazine.getDeviceId() == null) {
                    throw new IllegalArgumentException("盘匣不存在或未绑定设备: " + command.magazineId().value());
                }
                return magazine.getDeviceId();
            }
            throw new IllegalArgumentException("缺少设备ID或光驱ID，无法确定宿主设备");
        }
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null || drive.getDeviceId() == null) {
            throw new IllegalArgumentException("光驱不存在或未绑定设备: " + command.driveId().value());
        }
        return drive.getDeviceId();
    }

    private DeviceId resolveHostDeviceIdForClean(CreateTaskCommand command) {
        if (command.fileIds() == null || command.fileIds().isEmpty()) {
            throw new IllegalArgumentException("清理任务必须指定文件");
        }
        FileId firstFileId = command.fileIds().get(0);
        File file = fileRepository.getById(firstFileId);
        if (file == null) {
            throw new IllegalArgumentException("文件不存在: " + firstFileId.value());
        }
        List<FileBlock> blocks = fileRepository.listBlocksByFileId(firstFileId);
        LogicalDiscId logicalDiscId = blocks.isEmpty() ? null : blocks.get(0).getLogicalDiscId();
        LogicalDisc logicalDisc = logicalDiscId != null
                ? logicalDiscRepository.getById(logicalDiscId)
                : null;
        DiscId discId = logicalDisc != null ? logicalDisc.getDiscId() : null;
        if (discId == null) {
            throw new DomainException("逻辑盘尚未绑定物理盘，无法确定清理设备");
        }
        Disc disc = discRepository.getById(discId);
        if (disc == null || disc.getDeviceId() == null) {
            throw new IllegalStateException("物理盘不存在或未绑定设备: " + discId.value());
        }
        return disc.getDeviceId();
    }
}
