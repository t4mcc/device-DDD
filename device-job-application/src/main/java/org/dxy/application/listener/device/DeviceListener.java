package org.dxy.application.listener.device;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.*;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 设备底层执行监听器
 * 职责：接收底层设备事件 → 调用聚合方法进行状态转换 → 持久化 → 发布领域事件给 Saga  TODO:后续此处只发布command，交给handler处理
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceListener {

    private final EventBus eventBus;
    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    /**
     * 移盘成功
     */
    @EventListener
    @Transactional
    public void on(DiscMoveSucceededEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();

        Task task = taskRepository.load(taskId);
        Disc disc = discRepository.getById(discId);
        Drive drive = driveRepository.getById(driveId);

        DiscMoveSucceededCommand command = DiscMoveSucceededCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build();
        // 执行领域行为
        task.handle(command);
        disc.moveIn(driveId);
        drive.discInserted(discId);

        // 持久化
        taskRepository.update(task);
        discRepository.update(disc);
        driveRepository.update(drive);

        // 发布领域事件
        publishDomainEvents(task);
    }

    /**
     * 移盘失败
     */
    @EventListener
    @Transactional
    public void on(DiscMoveFailedEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();
        String errorCode = event.errorCode();
        String errorReason = event.errorReason();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);

        DiscMoveFailedCommand command = DiscMoveFailedCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build();

        task.handle(command);

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    /**
     * 刻录成功
     */
    @EventListener
    @Transactional
    public void on(BurnSucceededEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);


        BurnSucceededCommand command = BurnSucceededCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build();

        task.handle(command);
        drive.completeBurning();

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    /**
     * 刻录失败
     */
    @EventListener
    @Transactional
    public void on(BurnFailedEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();
        String errorCode = event.errorCode();
        String errorReason = event.errorReason();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);


        BurnFailedCommand command = BurnFailedCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build();
        task.handle(command);


        drive.burnFailed(errorCode, errorReason);

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    /**
     * 还盘成功
     */
    @EventListener
    @Transactional
    public void on(DiscReturnSucceededEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);

        DiscReturnSucceededCommand command = DiscReturnSucceededCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId).build();
        task.handle(command);

        drive.returnCompleted();

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    /**
     * 还盘失败（重要！必须处理，否则资源会卡住）
     */
    @EventListener
    @Transactional
    public void on(DiscReturnFailedEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();
        String errorCode = event.errorCode();
        String errorReason = event.errorReason();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);

        DiscReturnFailedCommand command = DiscReturnFailedCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build();
        task.handle(command);

        drive.returnFailed(errorCode, errorReason);

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    // ==================== 回迁 ====================

    @EventListener
    @Transactional
    public void on(MigrateSucceededEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);

        MigrateSucceededCommand command = MigrateSucceededCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build();

        task.handle(command);

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    @EventListener
    @Transactional
    public void on(MigrateFailedEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();
        String errorCode = event.errorCode();
        String errorReason = event.errorReason();

        Task task = taskRepository.load(taskId);
        Drive drive = driveRepository.getById(driveId);

        MigrateFailedCommand command = MigrateFailedCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build();

        task.handle(command);

        taskRepository.update(task);
        driveRepository.update(drive);

        publishDomainEvents(task);
    }

    // ==================== 清理 ====================

    @EventListener
    @Transactional
    public void on(CleanSucceededEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();

        Task task = taskRepository.load(taskId);

        CleanSucceededCommand command = CleanSucceededCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .build();

        task.handle(command);

        taskRepository.update(task);

        publishDomainEvents(task);
    }

    @EventListener
    @Transactional
    public void on(CleanFailedEvent event) {
        TaskId taskId = event.taskId();
        DiscId discId = event.discId();
        DriveId driveId = event.driveId();
        String errorCode = event.errorCode();
        String errorReason = event.errorReason();

        Task task = taskRepository.load(taskId);

        CleanFailedCommand command = CleanFailedCommand.builder()
                .taskId(taskId)
                .discId(discId)
                .driveId(driveId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build();

        task.handle(command);

        taskRepository.update(task);

        publishDomainEvents(task);
    }

    // ==================== 事件发布 ====================

    private void publishDomainEvents(Task task) {
        List<DomainEvent> events = task.pullEvents();
        if (!events.isEmpty()) {
            eventBus.post(events);
        }
    }
}