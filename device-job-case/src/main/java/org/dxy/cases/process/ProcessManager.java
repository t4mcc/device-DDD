package org.dxy.cases.process;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * Process Manager：唯一流程编排者。
 * <p>负责流程状态、动作执行、在途动作持久化、恢复与终态；补偿委派给
 * {@link CompensationPolicy}，不维护第二套 Saga 状态机。</p>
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

    protected abstract ProcessDefinition definition();

    /** 流程成功后的业务闭环（标记任务成功等）。 */
    protected abstract void onProcessCompleted(ProcessInstance instance);

    public void start(ProcessInstance instance) {
        instance.setDefinitionKey(definition().key());
        if (instance.getCurrentState() == null) {
            instance.setCurrentState(definition().initialState());
        }
        instance.setStatus(ProcessStatus.RUNNING);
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
        String next = definition().nextState(instance.getCurrentState(), eventType);
        if (next == null) {
            log.warn("[ProcessManager] unexpected completion | processId={}, state={}, inFlight={}, event={}",
                    instance.getProcessId(), instance.getCurrentState(), inFlight, eventType);
            return;
        }
        if (definition().isCompensable(inFlight)) {
            instance.getCompensationLog().add(CompensationEntry.builder()
                    .action(inFlight)
                    .context(new ProcessContext(instance).snapshot())
                    .completedAt(LocalDateTime.now())
                    .build());
        }
        instance.setInFlightAction(null);
        instance.setCurrentState(next);
        persist(instance);
        runNext(instance);
    }

    protected void runNext(ProcessInstance instance) {
        if (instance.getStatus() != ProcessStatus.RUNNING) {
            return;
        }
        if (instance.getInFlightAction() != null) {
            return;
        }
        if (definition().isTerminal(instance.getCurrentState())) {
            finish(instance);
            return;
        }
        ProcessContext context = new ProcessContext(instance);
        String action = definition().actionFor(instance.getCurrentState(), context);
        if (action == null) {
            finish(instance);
            return;
        }
        instance.setInFlightAction(action);
        persist(instance);
        try {
            definition().execute(action, context);
            if (definition().isCompletionAction(action)) {
                instance.setInFlightAction(null);
                finish(instance);
            }
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] action failed | processId={}, state={}, action={}",
                    instance.getProcessId(), instance.getCurrentState(), action, ex);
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
                || instance.getStatus() == ProcessStatus.MANUAL_REQUIRED) {
            return;
        }
        instance.setStatus(ProcessStatus.COMPENSATING);
        instance.setLastError(code + ": " + reason);
        persist(instance);

        CompensationResult result;
        try {
            result = compensationPolicy.compensate(instance);
        } catch (RuntimeException ex) {
            log.error("[ProcessManager] compensation crashed | processId={}", instance.getProcessId(), ex);
            result = CompensationResult.failed(java.util.List.of("compensation crashed: " + ex.getMessage()));
        }

        if (result.success()) {
            instance.setStatus(ProcessStatus.FAILED);
        } else {
            instance.setStatus(ProcessStatus.MANUAL_REQUIRED);
            instance.setLastError("compensation failed: " + result.message());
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
        stateStore.save(instance);
    }
}
