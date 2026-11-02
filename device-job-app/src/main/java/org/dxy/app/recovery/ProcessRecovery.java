package org.dxy.app.recovery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.ProcessInstance;
import org.dxy.cases.process.ProcessManager;
import org.dxy.cases.process.ProcessStateStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动恢复：扫描 process_instance 的 RUNNING 实例。
 * <p>停在状态边界（inFlightAction 为空）→ 继续；动作中崩溃（非空）→ 人工。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessRecovery {

    private final ProcessStateStore processStateStore;
    private final List<ProcessManager> managers;

    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        try {
            for (ProcessInstance instance : processStateStore.findRunning()) {
                ProcessManager manager = ownerOf(instance);
                if (manager == null) {
                    log.warn("[ProcessRecovery] unknown definition | processId={}, definitionKey={}",
                            instance.getProcessId(), instance.getDefinitionKey());
                    markManual(instance, "未知流程定义: " + instance.getDefinitionKey());
                    continue;
                }
                try {
                    manager.resume(instance);
                } catch (RuntimeException ex) {
                    log.error("[ProcessRecovery] resume failed | processId={}", instance.getProcessId(), ex);
                    manager.markManualRequired(instance, "恢复失败: " + ex.getMessage());
                }
            }
        } catch (RuntimeException ex) {
            log.error("[ProcessRecovery] scan process_instance failed", ex);
        }
    }

    private ProcessManager ownerOf(ProcessInstance instance) {
        return managers.stream()
                .filter(manager -> manager.supports(instance))
                .findFirst()
                .orElse(null);
    }

    private void markManual(ProcessInstance instance, String reason) {
        if (!managers.isEmpty()) {
            managers.get(0).markManualRequired(instance, reason);
        }
    }
}
