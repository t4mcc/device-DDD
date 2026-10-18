package org.dxy.app.recovery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.saga.MoveSaga;
import org.dxy.cases.saga.SagaState;
import org.dxy.cases.saga.SagaStateStore;
import org.dxy.type.constant.TaskType;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 启动恢复：扫描 saga_state 中 RUNNING 的 MOVE 任务。
 * <p>停在步骤边界（inFlightStep 为空）→ 按持久化计划继续；
 * 崩溃在动作中（inFlightStep 非空）→ 结果未知，转人工处理。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveSagaRecovery {

    private final SagaStateStore stateStore;
    private final MoveSaga moveSaga;

    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        try {
            for (SagaState state : stateStore.findRunning()) {
                if (state.getTaskType() != TaskType.MOVE) {
                    continue;
                }
                try {
                    moveSaga.resume(state);
                } catch (RuntimeException ex) {
                    log.error("[MoveSagaRecovery] resume failed | taskId={}", state.getTaskId().value(), ex);
                    moveSaga.markManualRequired(state, "恢复失败: " + ex.getMessage());
                }
            }
        } catch (RuntimeException ex) {
            log.error("[MoveSagaRecovery] scan failed", ex);
        }
    }
}
