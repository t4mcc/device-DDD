package org.dxy.app.recovery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.move.MoveProcessManager;
import org.dxy.cases.saga.SagaState;
import org.dxy.cases.saga.SagaStateStore;
import org.dxy.cases.saga.SagaStatus;
import org.dxy.type.constant.TaskType;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 启动恢复：扫描 process_instance 的 RUNNING 实例。
 * <p>停在状态边界（inFlightAction 为空）→ 继续；动作中崩溃（非空）→ 人工。
 * 同时把 saga_state 中遗留的 MOVE 行标记人工（已迁移到 process_instance）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessRecovery {

    private final ProcessStateStore processStateStore;
    private final MoveProcessManager moveProcessManager;
    private final SagaStateStore sagaStateStore;

    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        recoverProcessInstances();
        retireLegacyMoveStates();
    }

    private void recoverProcessInstances() {
        try {
            for (ProcessInstance instance : processStateStore.findRunning()) {
                try {
                    moveProcessManager.resume(instance);
                } catch (RuntimeException ex) {
                    log.error("[ProcessRecovery] resume failed | processId={}", instance.getProcessId(), ex);
                    moveProcessManager.markManualRequired(instance, "恢复失败: " + ex.getMessage());
                }
            }
        } catch (RuntimeException ex) {
            log.error("[ProcessRecovery] scan process_instance failed", ex);
        }
    }

    private void retireLegacyMoveStates() {
        try {
            for (SagaState state : sagaStateStore.findRunning()) {
                if (state.getTaskType() != TaskType.MOVE) {
                    continue;
                }
                state.setStatus(SagaStatus.MANUAL_REQUIRED);
                state.setLastError("legacy MOVE saga_state; migrated to Process Manager (process_instance)");
                sagaStateStore.save(state);
                log.warn("[ProcessRecovery] legacy MOVE state marked MANUAL_REQUIRED | taskId={}",
                        state.getTaskId().value());
            }
        } catch (RuntimeException ex) {
            log.error("[ProcessRecovery] scan saga_state failed", ex);
        }
    }
}
