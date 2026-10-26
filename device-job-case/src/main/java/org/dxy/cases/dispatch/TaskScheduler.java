package org.dxy.cases.dispatch;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.execution.TaskExecutor;
import org.dxy.cases.execution.TaskExecutorRegistry;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.ClearDriveFaultTaskCreatedEvent;
import org.dxy.domain.event.task.ClearRobotFaultTaskCreatedEvent;
import org.dxy.domain.event.task.CloseMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.EjectTrayTaskCreatedEvent;
import org.dxy.domain.event.task.HomeDrumTaskCreatedEvent;
import org.dxy.domain.event.task.HomeRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.MigrateTaskCreatedEvent;
import org.dxy.domain.event.task.MoveRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.MoveTaskCreatedEvent;
import org.dxy.domain.event.task.OpenMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.PickDiscTaskCreatedEvent;
import org.dxy.domain.event.task.PlaceDiscTaskCreatedEvent;
import org.dxy.domain.event.task.RetractTrayTaskCreatedEvent;
import org.dxy.domain.event.task.RotateDrumTaskCreatedEvent;
import org.dxy.domain.event.task.ScanTaskCreatedEvent;
import org.dxy.domain.event.task.TaskCancelledEvent;
import org.dxy.domain.event.task.TaskCompletedEvent;
import org.dxy.domain.event.task.TaskFailedEvent;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.TaskStatus;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 统一任务调度器：所有 TaskType 都按宿主设备逐个调度。
 */
@Slf4j
@Component("deviceTaskScheduler")
@RequiredArgsConstructor
public class TaskScheduler implements EventListener<BurnTaskCreatedEvent> {

    private final TaskRepository taskRepository;
    private final TaskExecutorRegistry executorRegistry;
    private final EventBus eventBus;

    @Subscribe
    @Override
    public void on(BurnTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(ScanTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(MigrateTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(MoveTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(OpenMagazineTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(CloseMagazineTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(PickDiscTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(PlaceDiscTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(EjectTrayTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(RetractTrayTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(RotateDrumTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(HomeDrumTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(MoveRobotArmTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(HomeRobotArmTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(ClearRobotFaultTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(ClearDriveFaultTaskCreatedEvent event) {
        schedule(event.taskId());
    }

    @Subscribe
    public void on(TaskCompletedEvent event) {
        scheduleNext(event.taskId());
    }

    @Subscribe
    public void on(TaskFailedEvent event) {
        scheduleNext(event.taskId());
    }

    @Subscribe
    public void on(TaskCancelledEvent event) {
        scheduleNext(event.taskId());
    }

    @org.springframework.context.event.EventListener(ApplicationReadyEvent.class)
    public void recoverPending() {
        List<Task> pending = taskRepository.findPending();
        Set<DeviceId> devices = new HashSet<>();
        for (Task task : pending) {
            if (task.getDeviceId() != null) {
                devices.add(task.getDeviceId());
            }
        }
        devices.forEach(this::scheduleDevice);
    }

    private void schedule(TaskId taskId) {
        Task task = taskRepository.getById(taskId).orElse(null);
        if (task == null || task.getDeviceId() == null) {
            return;
        }
        scheduleDevice(task.getDeviceId());
    }

    private void scheduleNext(TaskId taskId) {
        Task task = taskRepository.getById(taskId).orElse(null);
        if (task != null && task.getDeviceId() != null) {
            scheduleDevice(task.getDeviceId());
        }
    }

    private void scheduleDevice(DeviceId deviceId) {
        if (taskRepository.hasRunning(deviceId)) {
            return;
        }
        Task task = taskRepository.findNextPending(deviceId).orElse(null);
        if (task == null) {
            return;
        }
        TaskExecutor executor = executorRegistry.get(task.getTaskType());
        if (executor == null) {
            task.fail("NO_TASK_EXECUTOR", "未注册任务执行器: " + task.getTaskType());
            taskRepository.update(task);
            flush(task);
            scheduleDevice(deviceId);
            return;
        }

        log.info("[任务调度] 开始执行 | 任务ID={}, 任务类型={}, 设备ID={}",
                task.getTaskId().value(), task.getTaskType(), deviceId.value());
        task.start();
        taskRepository.update(task);
        flush(task);
        try {
            executor.execute(task);
        } catch (RuntimeException e) {
            log.error("[任务调度] 执行异常 | 任务ID={}, 任务类型={}",
                    task.getTaskId().value(), task.getTaskType(), e);
            Task latest = taskRepository.getById(task.getTaskId()).orElse(task);
            if (latest.getStatus() == TaskStatus.RUNNING) {
                latest.fail("TASK_EXECUTION_FAILED", e.getMessage());
                taskRepository.update(latest);
                flush(latest);
            }
        }

        Task latest = taskRepository.getById(task.getTaskId()).orElse(task);
        log.info("[任务调度] 执行结束 | 任务ID={}, 状态={}",
                latest.getTaskId().value(), latest.getStatus());
        if (isTerminal(latest.getStatus())) {
            scheduleDevice(deviceId);
        }
    }

    private boolean isTerminal(TaskStatus status) {
        return status == TaskStatus.SUCCESS || status == TaskStatus.FAILED || status == TaskStatus.CANCELLED;
    }

    private void flush(Task task) {
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
    }
}
