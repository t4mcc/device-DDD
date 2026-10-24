package org.dxy.cases.dispatch;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.cases.process.ProcessStartContext;
import org.dxy.cases.process.burn.BurnProcessManager;
import org.dxy.cases.process.device.DeviceActionTaskHandler;
import org.dxy.cases.process.migrate.MigrateProcessManager;
import org.dxy.cases.process.move.MoveTaskHandler;
import org.dxy.cases.process.scan.ScanProcessManager;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.DeviceActionTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 任务派发器：订阅任务创建事件，分配资源后按类型启动对应流程。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskDispatcher implements EventListener<BurnTaskCreatedEvent> {

    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final MoveTaskHandler moveTaskHandler;
    private final DeviceActionTaskHandler deviceActionTaskHandler;
    private final BurnProcessManager burnProcessManager;
    private final ScanProcessManager scanProcessManager;
    private final MigrateProcessManager migrateProcessManager;
    private final EventBus eventBus;

    @Subscribe
    @Override
    public void on(BurnTaskCreatedEvent event) {
        route(event.taskId());
    }

    @Subscribe
    public void on(ScanTaskCreatedEvent event) {
        route(event.taskId());
    }

    @Subscribe
    public void on(MigrateTaskCreatedEvent event) {
        route(event.taskId());
    }

    @Subscribe
    public void on(MoveTaskCreatedEvent event) {
        route(event.taskId());
    }

    @Subscribe
    public void on(DeviceActionTaskCreatedEvent event) {
        route(event.taskId());
    }

    private void route(TaskId taskId) {
        Task task = taskRepository.getById(taskId).orElse(null);
        if (task == null) {
            return;
        }
        if (task.getStatus() == TaskStatus.PENDING) {
            task.start();
            taskRepository.update(task);
            flush(task);
        }
        switch (task.getTaskType()) {
            case OPEN_MAGAZINE, CLOSE_MAGAZINE, PICK_DISC, PLACE_DISC, EJECT_TRAY, RETRACT_TRAY -> {
                deviceActionTaskHandler.handle(taskId);
                return;
            }
            default -> {
            }
        }
        if (task.getDiscId() == null) {
            List<Disc> available = discRepository.findAvailable();
            if (available.isEmpty()) {
                task.fail("NO_AVAILABLE_DISC", "没有可用的空白光盘");
                taskRepository.update(task);
                flush(task);
                return;
            }
            task.assignDiscAndDrive(available.get(0).getDiscId(), task.getDriveId());
            taskRepository.update(task);
            flush(task);
        }

        Disc disc = discRepository.getById(task.getDiscId());
        ProcessStartContext state = ProcessStartContext.builder()
                .taskId(task.getTaskId())
                .taskType(task.getTaskType())
                .deviceId(task.getDeviceId())
                .discId(task.getDiscId())
                .driveId(task.getDriveId())
                .sourceLocation(positionOf(disc != null ? disc.getCurrentLocation() : null))
                .homeLocation(homeLocationOf(task, disc))
                .build();

        log.info("[TaskDispatcher] route | taskId={}, taskType={}, discId={}, driveId={}",
                taskId.value(), task.getTaskType(),
                task.getDiscId() != null ? task.getDiscId().value() : null,
                task.getDriveId() != null ? task.getDriveId().value() : null);
        switch (task.getTaskType()) {
            case BURN -> burnProcessManager.start(state);
            case SCAN -> scanProcessManager.start(state);
            case MIGRATE -> migrateProcessManager.start(state);
            case MOVE -> moveTaskHandler.handle(taskId);
            case OPEN_MAGAZINE, CLOSE_MAGAZINE, PICK_DISC, PLACE_DISC, EJECT_TRAY, RETRACT_TRAY ->
                    deviceActionTaskHandler.handle(taskId);
        }
    }

    /** 装盘任务从光盘台账解析源位置，请求不再传坐标。 */
    private DiscPosition homeLocationOf(Task task, Disc disc) {
        if (task.getTaskType() != TaskType.MOVE) {
            return disc != null ? positionOf(disc.getHomeLocation()) : null;
        }
        return null;
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }

    /** 类型化位置 → 物理坐标（盘匣坐标由盘匣解析）。 */
    private DiscPosition positionOf(DiscLocation location) {
        if (location instanceof DiscLocation.InMagazineSlot slot) {
            Magazine magazine = magazineRepository.getById(slot.magazineId());
            return magazine != null ? magazine.toPosition(slot.slotIndex()) : null;
        }
        return null;
    }
}
