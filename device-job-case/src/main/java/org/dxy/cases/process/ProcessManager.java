package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * Process Manager 生命周期基类。
 * <p>负责流程状态、动作执行、在途动作持久化、取消/超时/重试、恢复与终态；
 * 失败/取消只做终态收敛，不执行逆序补偿。</p>
 */
@Slf4j
public abstract class ProcessManager {

    protected final ProcessStateStore stateStore;
    protected final TaskTerminationPolicy terminationPolicy;
    protected final EventBus eventBus;

    protected ProcessManager(ProcessStateStore stateStore,
                             TaskTerminationPolicy terminationPolicy,
                             EventBus eventBus) {
        this.stateStore = stateStore;
        this.terminationPolicy = terminationPolicy;
        this.eventBus = eventBus;
    }

    /** 按实例的 definitionKey 查找流程定义。 */
    protected abstract ProcessDefinition definitionFor(ProcessInstance instance);

    /** 当前 PM 是否负责该实例；用于多 PM 共享 EventBus 时过滤事件。 */
    public boolean supports(ProcessInstance instance) {
        return definitionFor(instance) != null;
    }

    /** 流程成功后的业务闭环（标记任务成功等）。 */
    protected abstract void onProcessCompleted(ProcessInstance instance);

    public void start(ProcessInstance instance) {
        ProcessDefinition definition = definitionFor(instance);
        if (definition == null) {
            throw new IllegalArgumentException("未注册流程定义: " + instance.getDefinitionKey());
        }
        instance.setDefinitionKey(definition.key());
        if (instance.getCurrentState() == null) {
            instance.setCurrentState(definition.initialState());
        }
        instance.setStatus(ProcessStatus.RUNNING);
        instance.setMaxRetries(definition.maxRetries());
        instance.setRetryCount(0);
        instance.setCancelRequested(false);
        instance.setLastProgressAt(LocalDateTime.now());
        instance.setDeadline(LocalDateTime.now().plus(definition.timeout()));
        persist(instance);
        runNext(instance);
    }

    /**
     * 完成事件入口：只有与当前 inFlightAction 对应的状态转移才推进。
     */
    protected void onCompleted(TaskId taskId, String eventType) {
        if (taskId == null) {
            return;
        }
        ProcessInstance instance = stateStore.get(taskId.value());
        if (instance == null || instance.getStatus() != ProcessStatus.RUNNING) {
            return;
        }
        String inFlight = instance.getInFlightAction();
        if (inFlight == null) {
            log.warn("[ProcessManager] completion without in-flight action | processId={}, event={}",
                    instance.getProcessId(), eventType);
            return;
        }
        ProcessDefinition definition = definitionFor(instance);
        if (definition == null) {
            return;
        }
        String next = definition.nextState(instance.getCurrentState(), eventType);
        if (next == null) {
            log.warn("[ProcessManager] unexpected completion | processId={}, state={}, inFlight={}, event={}",
                    instance.getProcessId(), instance.getCurrentState(), inFlight, eventType);
            return;
        }
        instance.setInFlightAction(null);
        instance.setRetryCount(0);
        instance.setCurrentState(next);
        persist(instance);
        if (instance.isCancelRequested()) {
            cancelNow(instance, "取消请求已在动作边界生效");
            return;
        }
        runNext(instance);
    }

    protected void runNext(ProcessInstance instance) {
        if (instance.getStatus() != ProcessStatus.RUNNING) {
            return;
        }
        if (instance.getInFlightAction() != null) {
            return;
        }
        ProcessDefinition definition = definitionFor(instance);
        if (definition == null) {
            markManualRequired(instance, "未注册流程定义: " + instance.getDefinitionKey());
            return;
        }
        if (definition.isTerminal(instance.getCurrentState())) {
            finish(instance);
            return;
        }
        ProcessContext context = new ProcessContext(instance);
        String action = definition.actionFor(instance.getCurrentState(), context);
        if (action == null) {
            finish(instance);
            return;
        }
        instance.setInFlightAction(action);
        persist(instance);
        try {
            definition.execute(action, context);
            if (definition.isCompletionAction(action)) {
                instance.setInFlightAction(null);
                finish(instance);
            }
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] action failed | processId={}, state={}, action={}",
                    instance.getProcessId(), instance.getCurrentState(), action, ex);
            if (definition.isRetryable(action) && instance.getRetryCount() < definition.maxRetries()) {
                instance.setRetryCount(instance.getRetryCount() + 1);
                instance.setInFlightAction(null);
                persist(instance);
                log.warn("[ProcessManager] retry action | processId={}, action={}, retry={}/{}",
                        instance.getProcessId(), action, instance.getRetryCount(), instance.getMaxRetries());
                runNext(instance);
                return;
            }
            fail(instance, "PROCESS_ACTION_FAILED:" + action, ex.getMessage());
        }
    }

    protected void finish(ProcessInstance instance) {
        instance.setInFlightAction(null);
        instance.setCurrentState("COMPLETED");
        instance.setStatus(ProcessStatus.COMPLETED);
        persist(instance);
        try {
            onProcessCompleted(instance);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] complete failed | processId={}", instance.getProcessId(), ex);
            markManualRequired(instance, "完成流程失败: " + ex.getMessage());
            return;
        }
        stateStore.remove(instance.getProcessId());
    }

    protected void fail(ProcessInstance instance, String code, String reason) {
        if (instance.getStatus() == ProcessStatus.COMPLETED
                || instance.getStatus() == ProcessStatus.CANCELLED
                || instance.getStatus() == ProcessStatus.MANUAL_REQUIRED) {
            return;
        }
        instance.setStatus(ProcessStatus.FAILED);
        instance.setLastError(code + ": " + reason);
        persist(instance);

        TaskId taskId = TaskId.builder().value(instance.getProcessId()).build();
        DriveId driveId = new ProcessContext(instance).driveId();
        try {
            terminationPolicy.onFailure(taskId, driveId, code, reason);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] termination failed | processId={}", instance.getProcessId(), ex);
        }
    }

    /**
     * 取消：动作中不强行打断，记录 cancelRequested，等待完成事件后直接进入终态。
     */
    public void cancel(ProcessInstance instance, String reason) {
        if (instance == null || instance.getStatus() != ProcessStatus.RUNNING) {
            return;
        }
        if (instance.getInFlightAction() != null) {
            instance.setCancelRequested(true);
            instance.setLastError("CANCEL_REQUESTED: " + reason);
            persist(instance);
            log.info("[ProcessManager] cancel requested during in-flight action | processId={}, action={}",
                    instance.getProcessId(), instance.getInFlightAction());
            return;
        }
        cancelNow(instance, reason);
    }

    protected void cancelNow(ProcessInstance instance, String reason) {
        instance.setStatus(ProcessStatus.CANCELLED);
        instance.setCancelRequested(true);
        instance.setLastError("CANCELLED: " + reason);
        persist(instance);

        TaskId taskId = TaskId.builder().value(instance.getProcessId()).build();
        DriveId driveId = new ProcessContext(instance).driveId();
        try {
            terminationPolicy.onCancelled(taskId, driveId, reason);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] cancel termination failed | processId={}", instance.getProcessId(), ex);
        }
    }

    public void resume(ProcessInstance instance) {
        if (instance == null) {
            return;
        }
        if (instance.getInFlightAction() != null) {
            markManualRequired(instance, "重启时存在未完成动作: " + instance.getInFlightAction());
            return;
        }
        if (instance.isCancelRequested()) {
            cancelNow(instance, "重启前已请求取消");
            return;
        }
        instance.setStatus(ProcessStatus.RUNNING);
        persist(instance);
        runNext(instance);
    }

    public void markManualRequired(ProcessInstance instance, String reason) {
        instance.setStatus(ProcessStatus.MANUAL_REQUIRED);
        instance.setLastError(reason);
        persist(instance);
        TaskId taskId = TaskId.builder().value(instance.getProcessId()).build();
        DriveId driveId = new ProcessContext(instance).driveId();
        try {
            terminationPolicy.onManualRequired(taskId, driveId, reason);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] manual-required cleanup failed | processId={}",
                    instance.getProcessId(), ex);
        }
    }

    private void persist(ProcessInstance instance) {
        if (instance.getStatus() == ProcessStatus.RUNNING) {
            instance.setLastProgressAt(LocalDateTime.now());
        }
        stateStore.save(instance);
    }
}
