package org.dxy.app.watchdog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.ProcessInstance;
import org.dxy.cases.process.ProcessManager;
import org.dxy.cases.process.ProcessStateStore;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 长流程 watchdog：扫描超时/卡住的 RUNNING 实例，转人工并告警。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessWatchdog {

    private final ProcessStateStore stateStore;
    private final List<ProcessManager> managers;

    @Scheduled(fixedDelayString = "${device-job.process.watchdog-interval-ms:60000}")
    public void scan() {
        LocalDateTime now = LocalDateTime.now();
        for (ProcessInstance instance : stateStore.findRunning()) {
            if (instance.getDeadline() != null && now.isAfter(instance.getDeadline())) {
                log.warn("[ProcessWatchdog] timeout | processId={}, state={}, inFlight={}, deadline={}",
                        instance.getProcessId(), instance.getCurrentState(),
                        instance.getInFlightAction(), instance.getDeadline());
                markManual(instance, "PROCESS_TIMEOUT");
            }
        }
    }

    private void markManual(ProcessInstance instance, String reason) {
        ProcessManager owner = managers.stream()
                .filter(manager -> manager.supports(instance))
                .findFirst()
                .orElse(null);
        if (owner == null && !managers.isEmpty()) {
            owner = managers.get(0);
        }
        if (owner != null) {
            owner.markManualRequired(instance, reason);
        }
    }
}
