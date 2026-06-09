package org.dxy.application.saga;

import com.google.common.eventbus.Subscribe;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.application.saga.event.ResourcesAllocatedEvent;
import org.dxy.domain.command.burn.BurnDiscCommand;
import org.dxy.domain.command.burn.MoveDiscCommand;
import org.dxy.domain.command.burn.ResourcesAllocatedCommand;
import org.dxy.domain.command.burn.ReturnDiscCommand;
import org.dxy.domain.command.task.TaskCompletedCommand;
import org.dxy.domain.command.task.TaskStartedCommand;
import org.dxy.domain.event.task.TaskCreatedEvent;
import org.dxy.domain.event.disc.DiscReturnedToSlotEvent;
import org.dxy.domain.event.drive.DriveCompletedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TaskSaga {

    private final CommandDispatcher dispatcher;

    public TaskSaga(CommandDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    @Subscribe
    public void on(TaskCreatedEvent event) {
        log.info("[Saga] 任务创建，类型={} | event={}", event);
        if (event.taskType() == TaskType.DEVICE_CONFIG) {
            return;
        }
        dispatcher.dispatch(ResourcesAllocatedCommand.builder()
                .taskId(event.taskId())
                .build());
    }

    @Subscribe
    public void on(ResourcesAllocatedEvent event) {
        if (event.taskId() == null) {
            log.warn("[Saga] ResourcesAllocated跳过，taskId=null");
            return;
        }
        log.info("[Saga] 资源分配完成 | event={}", event);
        if (event.taskType() == TaskType.CLEANUP) {
            return;
        }

        dispatcher.dispatch(TaskStartedCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType()).build());
        dispatcher.dispatch(MoveDiscCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType())
                .discId(event.discId()).driveId(event.driveId()).build());
    }

    @Subscribe
    public void on(DriveLoadedEvent event) {
        if (event.taskId() == null) {
            log.warn("[Saga] DriveLoaded跳过，taskId=null | driveId={}", event.driveId());
            return;
        }
        log.info("[Saga] 光驱已装载 | event{}", event);

        dispatcher.dispatch(BurnDiscCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType())
                .discId(event.discId()).driveId(event.driveId()).build());
    }

    @Subscribe
    public void on(DriveCompletedEvent event) {
        if (event.taskId() == null) {
            log.warn("[Saga] DriveCompleted跳过，taskId=null | driveId={}", event.driveId());
            return;
        }
        log.info("[Saga] 刻录完成 | event={}", event);

        dispatcher.dispatch(ReturnDiscCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType())
                .discId(event.discId()).driveId(event.driveId()).build());
    }

    @Subscribe
    public void on(DiscReturnedToSlotEvent event) {
        log.info("[Saga] 还盘完成 | taskId={}", event.taskId());

        dispatcher.dispatch(TaskCompletedCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType()).build());
    }
}
