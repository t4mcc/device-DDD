package org.dxy.infrastructure.listener;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.task.TaskBurnStartedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskCreatedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.event.task.TaskMigrateStartedEvent;
import org.dxy.domain.event.task.TaskResourcesAllocatedEvent;
import org.dxy.domain.event.task.TaskRetriedEvent;
import org.dxy.domain.event.task.TaskScanStartedEvent;
import org.dxy.infrastructure.service.TaskStatusViewService;
import org.dxy.type.po.TaskStatusViewPO;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskStatusViewListener implements EventListener<TaskCreatedEvent> {

    private final TaskStatusViewService service;

    @Subscribe
    @Override
    public void on(TaskCreatedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder()
                .taskId(event.taskId().value())
                .taskType(event.taskType().name())
                .sourceLocation(event.source() != null ? event.source().getType().name() + ":" + event.source().getResourceId() : null)
                .targetLocation(event.target() != null ? event.target().getType().name() + ":" + event.target().getResourceId() : null)
                .status("CREATED")
                .currentStep("INIT")
                .retryCount(0)
                .build();
        service.insert(po);
        log.info("[TaskStatusView] 任务创建投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskResourcesAllocatedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .discId(event.discId().value()).driveId(event.driveId().value())
                .status("PENDING").currentStep("ALLOCATING").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 资源分配投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskBurnStartedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .discId(event.discId().value()).driveId(event.driveId().value())
                .status("EXECUTING").currentStep("BURNING").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 刻录开始投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskScanStartedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .discId(event.discId().value()).driveId(event.driveId().value())
                .status("EXECUTING").currentStep("SCANNING").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 扫描开始投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskMigrateStartedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .discId(event.discId().value()).driveId(event.driveId().value())
                .status("EXECUTING").currentStep("MIGRATING").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 回迁开始投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskCompletedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .status("COMPLETED").currentStep("COMPLETED").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 任务完成投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .status("FAILED").errorCode(event.errorCode()).errorReason(event.errorReason()).build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 任务失败投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskCancelledEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .status("CANCELLED").currentStep("CANCELLED").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 任务取消投影 | taskId={}", event.taskId().value());
    }

    @Subscribe
    public void on(TaskRetriedEvent event) {
        TaskStatusViewPO po = TaskStatusViewPO.builder().taskId(event.taskId().value())
                .retryCount(event.retryCount()).status("EXECUTING").currentStep("INIT").build();
        service.updateByTaskId(po);
        log.info("[TaskStatusView] 任务重试投影 | taskId={}, retry={}", event.taskId().value(), event.retryCount());
    }
}
