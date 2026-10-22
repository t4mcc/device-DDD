package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Process Manager：唯一流程编排者。
 * <p>负责流程状态、动作执行、在途动作持久化、取消/超时/重试、恢复与终态；
 * 补偿委派给 {@link CompensationPolicy}，不维护第二套 Saga 状态机。</p>
 */
@Slf4j
public abstract class ProcessManager {

    protected final ProcessStateStore stateStore;
    protected final CompensationPolicy compensationPolicy;
    protected final EventBus eventBus;

    protected ProcessManager(ProcessStateStore stateStore,
                             CompensationPolicy compensationPolicy,
                             EventBus eventBus) {
        this.stateStore = stateStore;
        this.compensationPolicy = compensationPolicy;
        this.eventBus = eventBus;
    }

    /** 按实例的 definitionKey 查找流程定义。 */
    protected abstract ProcessDefinition definitionFor(ProcessInstance instance);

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
            markManualRequired(instance, "未注册流程定义: " + instance.getDefinitionKey());
            return;
        }
        String next = definition.nextState(instance.getCurrentState(), eventType);
        if (next == null) {
            log.warn("[ProcessManager] unexpected completion | processId={}, state={}, inFlight={}, event={}",
                    instance.getProcessId(), instance.getCurrentState(), inFlight, eventType);
            return;
        }
        if (definition.isCompensable(inFlight)) {
            instance.getCompensationLog().add(CompensationEntry.builder()
                    .action(inFlight)
                    .context(new ProcessContext(instance).snapshot())
                    .completedAt(LocalDateTime.now())
                    .build());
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
        instance.setStatus(ProcessStatus.COMPENSATING);
        instance.setLastError(code + ": " + reason);
        persist(instance);

        CompensationResult result;
        try {
            result = compensationPolicy.compensate(instance, ProcessTermination.FAILURE);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] compensation crashed | processId={}", instance.getProcessId(), ex);
            result = CompensationResult.failed(List.of("compensation crashed: " + ex.getMessage()));
        }

        if (result.success()) {
            instance.setStatus(ProcessStatus.FAILED);
        } else {
            instance.setStatus(ProcessStatus.MANUAL_REQUIRED);
            instance.setLastError("compensation failed: " + result.message());
        }
        persist(instance);
    }

    /**
     * 取消：动作中不强行打断，记录 cancelRequested，等待完成事件后进入取消补偿。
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
        instance.setStatus(ProcessStatus.COMPENSATING);
        instance.setCancelRequested(true);
        instance.setLastError("CANCELLED: " + reason);
        persist(instance);

        CompensationResult result;
        try {
            result = compensationPolicy.compensate(instance, ProcessTermination.CANCELLATION);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] cancel compensation crashed | processId={}", instance.getProcessId(), ex);
            result = CompensationResult.failed(List.of("compensation crashed: " + ex.getMessage()));
        }

        if (result.success()) {
            instance.setStatus(ProcessStatus.CANCELLED);
        } else {
            instance.setStatus(ProcessStatus.MANUAL_REQUIRED);
            instance.setLastError("cancel compensation failed: " + result.message());
        }
        persist(instance);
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
            compensationPolicy.onFailure(taskId, driveId, "MANUAL_REQUIRED", reason);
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
