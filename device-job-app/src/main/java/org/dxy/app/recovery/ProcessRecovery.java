package org.dxy.app.recovery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.TaskProcessManager;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * 启动恢复：扫描 process_instance 的 RUNNING 实例。
 * <p>停在状态边界（inFlightAction 为空）→ 继续；动作中崩溃（非空）→ 人工。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessRecovery {

    private final ProcessStateStore processStateStore;
    private final TaskProcessManager taskProcessManager;

    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        try {
            for (ProcessInstance instance : processStateStore.findRunning()) {
                try {
                    taskProcessManager.resume(instance);
                } catch (RuntimeException ex) {
                    log.error("[ProcessRecovery] resume failed | processId={}", instance.getProcessId(), ex);
                    taskProcessManager.markManualRequired(instance, "恢复失败: " + ex.getMessage());
                }
            }
        } catch (RuntimeException ex) {
            log.error("[ProcessRecovery] scan process_instance failed", ex);
        }
    }
}
