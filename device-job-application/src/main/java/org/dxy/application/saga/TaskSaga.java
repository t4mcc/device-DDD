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
import org.dxy.domain.event.burn.TaskCreatedEvent;
import org.dxy.domain.event.disc.DiscReturnedToSlotEvent;
import org.dxy.domain.event.drive.DriveCompletedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TaskSaga {

    private final CommandDispatcher dispatcher;
    private final TaskWorkflowStateRepository stateRepo;

    public TaskSaga(CommandDispatcher dispatcher, TaskWorkflowStateRepository stateRepo) {
        this.dispatcher = dispatcher;
        this.stateRepo = stateRepo;
    }

    @Subscribe
    public void on(TaskCreatedEvent event) {
        log.info("[Saga] 任务创建，类型={} | taskId={}", event.taskType(), event.taskId());
        if (event.taskType() == TaskType.DEVICE_CONFIG) {
            return;
        }
        stateRepo.save(new TaskWorkflowState(event.taskId(), event.taskType()));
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
        log.info("[Saga] 资源分配完成 | taskId={}, type={}", event.taskId(), event.taskType());
        if (event.taskType() == TaskType.CLEANUP) {
            return;
        }

        TaskWorkflowState state = stateRepo.load(event.taskId());
        if (state == null || state.getStatus() != TaskWorkflowStatus.CREATED) {
            log.warn("[Saga] 跳过重复或乱序的ResourcesAllocated | taskId={}, state={}", event.taskId(),
                    state != null ? state.getStatus() : "null");
            return;
        }

        ResourceAllocation allocation = new ResourceAllocation(event.discId(), event.driveId());
        state.markResourcesAllocated(allocation);
        stateRepo.update(state);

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
        log.info("[Saga] 光驱已装载 | taskId={}", event.taskId());

        TaskWorkflowState state = stateRepo.load(event.taskId());
        if (state == null || state.getStatus() != TaskWorkflowStatus.RESOURCES_ALLOCATED) {
            log.warn("[Saga] 跳过重复或乱序的DriveLoaded | taskId={}, state={}", event.taskId(),
                    state != null ? state.getStatus() : "null");
            return;
        }

        state.markDiscMoved();
        stateRepo.update(state);

        ResourceAllocation allocation = state.getAllocation();
        dispatcher.dispatch(BurnDiscCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType())
                .discId(allocation.discId()).driveId(allocation.driveId()).build());
    }

    @Subscribe
    public void on(DriveCompletedEvent event) {
        if (event.taskId() == null) {
            log.warn("[Saga] DriveCompleted跳过，taskId=null | driveId={}", event.driveId());
            return;
        }
        log.info("[Saga] 刻录完成 | taskId={}", event.taskId());

        TaskWorkflowState state = stateRepo.load(event.taskId());
        if (state == null || state.getStatus() != TaskWorkflowStatus.DISC_MOVED) {
            log.warn("[Saga] 跳过重复或乱序的DriveCompleted | taskId={}, state={}", event.taskId(),
                    state != null ? state.getStatus() : "null");
            return;
        }

        state.markBurning();
        stateRepo.update(state);

        ResourceAllocation allocation = state.getAllocation();
        dispatcher.dispatch(ReturnDiscCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType())
                .discId(allocation.discId()).driveId(allocation.driveId()).build());
    }

    @Subscribe
    public void on(DiscReturnedToSlotEvent event) {
        log.info("[Saga] 还盘完成 | taskId={}", event.taskId());

        TaskWorkflowState state = stateRepo.load(event.taskId());
        if (state == null || state.getStatus() != TaskWorkflowStatus.BURNING) {
            log.warn("[Saga] 跳过重复或乱序的DiscReturned | taskId={}, state={}", event.taskId(),
                    state != null ? state.getStatus() : "null");
            return;
        }

        state.markCompleted();
        stateRepo.update(state);

        dispatcher.dispatch(TaskCompletedCommand.builder()
                .taskId(event.taskId()).taskType(event.taskType()).build());
    }
}
