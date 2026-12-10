package org.dxy.cases.dispatch;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.execution.TaskExecutor;
import org.dxy.cases.execution.TaskExecutorRegistry;
import org.dxy.cases.scheduling.strategy.TaskExecutionStrategyFactory;
import org.dxy.cases.support.TaskDeviceResolver;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.task.BurnTaskCreatedEvent;
import org.dxy.domain.event.task.ClearDriveFaultTaskCreatedEvent;
import org.dxy.domain.event.task.ClearRobotFaultTaskCreatedEvent;
import org.dxy.domain.event.task.CloseMagazineTaskCreatedEvent;
import org.dxy.domain.event.task.EjectTrayTaskCreatedEvent;
import org.dxy.domain.event.task.HomeDrumTaskCreatedEvent;
import org.dxy.domain.event.task.HomeRobotArmTaskCreatedEvent;
import org.dxy.domain.event.task.InitializeSlotTaskCreatedEvent;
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
import org.dxy.domain.model.vo.TaskStatus;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 统一任务调度器：所有 TaskType 都按宿主设备逐个调度。
 */
@Slf4j
@Component("deviceTaskScheduler")
// 排在终态收敛策略之后：先释放设备锁/资源，再决定是否启动下一个任务
@Order(100)
@RequiredArgsConstructor
public class TaskScheduler implements EventListener<BurnTaskCreatedEvent> {

    private final TaskRepository taskRepository;
    private final TaskExecutorRegistry executorRegistry;
    private final TaskExecutionStrategyFactory executionStrategyFactory;
    private final TaskDeviceResolver deviceResolver;
    private final ProcessRepository processRepository;
    private final EventBus eventBus;

    /** 正在调度中的设备，保证同一设备串行调度并避免事件重入递归。 */
    private final Set<Long> dispatchingDevices = ConcurrentHashMap.newKeySet();

    @PostConstruct
    void init() {
        log.info("[任务调度] 初始化完成");
    }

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
    public void on(InitializeSlotTaskCreatedEvent event) {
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

    /**
     * 启动恢复：先清理上个进程遗留的 RUNNING 任务，再调度所有存在 PENDING 任务的设备。
     */
    @org.springframework.context.event.EventListener(ApplicationReadyEvent.class)
    public void recoverPending() {
        discardInterruptedTasks();
        schedulePendingDevices();
    }

    /**
     * 兜底巡检：即使漏掉完成事件，也不会让设备永久停在“等待”状态。
     */
    @Scheduled(fixedDelayString = "${device-job.scheduler.sweep-interval-ms:30000}")
    public void sweep() {
        try {
            discardInterruptedTasks();
            schedulePendingDevices();
        } catch (RuntimeException e) {
            log.error("[任务调度] 巡检异常", e);
        }
    }

    /**
     * 收集所有存在 PENDING 任务的设备并逐个调度；单个设备异常不影响其他设备。
     */
    private void schedulePendingDevices() {
        Set<DeviceId> devices = new LinkedHashSet<>();
        for (Task task : taskRepository.listPending()) {
            if (deviceResolver.resolve(task) != null) {
                devices.add(deviceResolver.resolve(task));
            }
        }
        for (DeviceId deviceId : devices) {
            try {
                scheduleDevice(deviceId);
            } catch (RuntimeException e) {
                log.error("[任务调度] 调度异常 | 设备ID={}", deviceId.value(), e);
            }
        }
    }

    /**
     * 清理没有任何执行载体（无活跃流程实例、也不在调度线程中）的 RUNNING 任务。
     */
    private void discardInterruptedTasks() {
        for (Task running : taskRepository.listRunning()) {
            DeviceId deviceId = deviceResolver.resolve(running);
            if (deviceId == null) {
                failInterruptedIfOrphan(running);
                continue;
            }
            Long deviceKey = deviceId.value();
            // 设备正在调度时跳过，避免把刚启动、尚未落终态的任务误判为遗留任务
            if (!dispatchingDevices.add(deviceKey)) {
                continue;
            }
            try {
                failInterruptedIfOrphan(running);
            } finally {
                dispatchingDevices.remove(deviceKey);
            }
        }
    }

    /**
     * 二次校验后把孤立 RUNNING 任务置为失败：任务可能已被其他线程推进到终态，避免误杀。
     */
    private void failInterruptedIfOrphan(Task running) {
        if (isInFlight(running)) {
            return;
        }
        Task latest = taskRepository.getById(running.getTaskId());
        if (latest == null || latest.getStatus() != TaskStatus.RUNNING || isInFlight(latest)) {
            return;
        }
        log.warn("[任务调度] 清理未正常结束的任务 | 任务ID={}, 设备ID={}",
                latest.getTaskId().value(),
                deviceResolver.resolve(latest) != null ? deviceResolver.resolve(latest).value() : null);
        latest.fail("TASK_INTERRUPTED", "任务执行未正常结束，已自动标记失败");
        taskRepository.update(latest);
        flush(latest);
    }

    /**
     * 任务是否仍在执行：长流程以 ProcessStateStore 中 RUNNING 的流程实例为准。
     */
    private boolean isInFlight(Task task) {
        return processRepository.hasRunning(task.getTaskId());
    }

    private void schedule(TaskId taskId) {
        log.info("[任务调度] 收到任务事件 | 任务ID={}", taskId.value());
        Task task = taskRepository.getById(taskId);
        if (task == null || deviceResolver.resolve(task) == null) {
            log.warn("[任务调度] 任务或宿主设备不存在 | 任务ID={}", taskId.value());
            return;
        }
        log.info("[任务调度] 准备调度 | 任务ID={}, 状态={}, 设备ID={}",
                taskId.value(), task.getStatus(), deviceResolver.resolve(task).value());
        scheduleDevice(deviceResolver.resolve(task));
    }

    private void scheduleNext(TaskId taskId) {
        Task task = taskRepository.getById(taskId);
        if (task != null && deviceResolver.resolve(task) != null) {
            scheduleDevice(deviceResolver.resolve(task));
        }
    }

    /**
     * 单设备串行调度：持有该设备的调度权后，循环「检查运行中任务 → 取下一个 PENDING → 执行」。
     * <p>同一设备并发进入时直接返回，由正在调度的线程继续取任务；同步任务结束后继续循环，
     * 长流程任务仍为 RUNNING 时退出，等完成事件或巡检再次触发。</p>
     */
    private void scheduleDevice(DeviceId deviceId) {
        Long deviceKey = deviceId.value();
        // 同一设备只允许一个调度线程，既保证串行，也避免完成事件同步回调造成递归
        if (!dispatchingDevices.add(deviceKey)) {
            return;
        }
        try {
            while (true) {
                // 设备有真正执行中的任务时等待（流程任务由流程实例判定，孤立 RUNNING 会被清理）
                Task running = findRunningTask(deviceId);
                if (running != null) {
                    log.debug("[任务调度] 设备正在执行任务，等待完成 | 设备ID={}, 任务ID={}",
                            deviceKey, running.getTaskId().value());
                    return;
                }
                Task task = taskRepository.listPending().stream()
                        .filter(candidate -> deviceId.equals(deviceResolver.resolve(candidate)))
                        .findFirst().orElse(null);
                if (task == null) {
                    log.debug("[任务调度] 没有待执行任务 | 设备ID={}", deviceKey);
                    return;
                }
                TaskExecutor executor = executorRegistry.get(task.getTaskType());
                if (executor == null) {
                    task.fail("NO_TASK_EXECUTOR", "未注册任务执行器: " + task.getTaskType());
                    taskRepository.update(task);
                    flush(task);
                    continue;
                }

                log.info("[任务调度] 开始执行 | 任务ID={}, 任务类型={}, 设备ID={}",
                        task.getTaskId().value(), task.getTaskType(), deviceKey);
                task.start();
                taskRepository.update(task);
                flush(task);
                try {
                    executionStrategyFactory.execute(task);
                    if (isTerminal(task.getStatus())) {
                        taskRepository.update(task);
                        flush(task);
                    }
                } catch (RuntimeException e) {
                    log.error("[任务调度] 执行异常 | 任务ID={}, 任务类型={}",
                            task.getTaskId().value(), task.getTaskType(), e);
                    Task latest = taskRepository.getById(task.getTaskId());
                    if (latest == null) {
                        latest = task;
                    }
                    if (latest.getStatus() == TaskStatus.RUNNING) {
                        latest.fail("TASK_EXECUTION_FAILED", e.getMessage());
                        taskRepository.update(latest);
                        flush(latest);
                    }
                }

                Task latest = taskRepository.getById(task.getTaskId());
                if (latest == null) {
                    latest = task;
                }
                log.info("[任务调度] 执行结束 | 任务ID={}, 状态={}",
                        latest.getTaskId().value(), latest.getStatus());
                // 长流程任务仍在执行：退出本轮，等落终态后的完成/失败事件再继续
                if (!isTerminal(latest.getStatus())) {
                    return;
                }
            }
        } finally {
            dispatchingDevices.remove(deviceKey);
        }
    }

    /**
     * 返回设备上真正执行中的任务；顺手清理没有执行载体的孤立 RUNNING 任务。
     */
    private Task findRunningTask(DeviceId deviceId) {
        for (Task running : taskRepository.listRunning()) {
            if (deviceResolver.resolve(running) == null
                    || !deviceId.value().equals(deviceResolver.resolve(running).value())) {
                continue;
            }
            if (isInFlight(running)) {
                return running;
            }
            failInterruptedIfOrphan(running);
        }
        return null;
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
