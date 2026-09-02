package org.dxy.application.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.out.ProcessRecordRepository;
import org.dxy.domain.event.burn.BurnBurnedEvent;
import org.dxy.domain.event.burn.BurnMovedEvent;
import org.dxy.domain.event.burn.BurnResourcesAllocatedEvent;
import org.dxy.domain.event.burn.BurnReturnedEvent;
import org.dxy.domain.event.migrate.MigrateFetchedEvent;
import org.dxy.domain.event.migrate.MigrateMovedEvent;
import org.dxy.domain.event.migrate.MigrateResourcesAllocatedEvent;
import org.dxy.domain.event.migrate.MigrateReturnedEvent;
import org.dxy.domain.event.scan.ScanMovedEvent;
import org.dxy.domain.event.scan.ScanResourcesAllocatedEvent;
import org.dxy.domain.event.scan.ScanReturnedEvent;
import org.dxy.domain.event.scan.ScanScannedEvent;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.event.transport.TransportJobCreatedEvent;
import org.dxy.domain.event.transport.TransportJobEjectEvent;
import org.dxy.domain.event.transport.TransportJobFailedEvent;
import org.dxy.domain.event.transport.TransportJobMoveToDriveEvent;
import org.dxy.domain.event.transport.TransportJobReturnToSlotEvent;
import org.dxy.type.constant.FlowType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 流程记录监听器（事件投影）。
 *
 * <p>监听所有流程相关事件，每步产生一条记录（含命令信息），自动写入流程记录表。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessRecordListener {

    private final ProcessRecordRepository processRecordRepository;
    private final ObjectMapper objectMapper;

    // ========== Burn 流程事件 ==========

    @Subscribe
    public void on(BurnResourcesAllocatedEvent event) {
        save(event.burnId().value(), FlowType.BURN,
                "RESERVED", "SUCCEEDED",
                "MoveDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(BurnMovedEvent event) {
        save(event.burnId().value(), FlowType.BURN,
                "MOVED", "SUCCEEDED",
                "BurnDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(BurnBurnedEvent event) {
        save(event.burnId().value(), FlowType.BURN,
                "BURNED", "SUCCEEDED",
                "ReturnDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(BurnReturnedEvent event) {
        save(event.burnId().value(), FlowType.BURN,
                "RETURNED", "SUCCEEDED",
                null, null, null,
                null, null);
    }

    // ========== Migrate 流程事件 ==========

    @Subscribe
    public void on(MigrateResourcesAllocatedEvent event) {
        save(event.migrateId().value(), FlowType.MIGRATE,
                "RESERVED", "SUCCEEDED",
                "MoveDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(MigrateMovedEvent event) {
        save(event.migrateId().value(), FlowType.MIGRATE,
                "MOVED", "SUCCEEDED",
                "FetchDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(MigrateFetchedEvent event) {
        save(event.migrateId().value(), FlowType.MIGRATE,
                "FETCHED", "SUCCEEDED",
                null, null, null,
                null, null);
    }

    @Subscribe
    public void on(MigrateReturnedEvent event) {
        save(event.migrateId().value(), FlowType.MIGRATE,
                "RETURNED", "SUCCEEDED",
                null, null, null,
                null, null);
    }

    // ========== Scan 流程事件 ==========

    @Subscribe
    public void on(ScanResourcesAllocatedEvent event) {
        save(event.scanId().value(), FlowType.SCAN,
                "RESERVED", "SUCCEEDED",
                "MoveDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(ScanMovedEvent event) {
        save(event.scanId().value(), FlowType.SCAN,
                "MOVED", "SUCCEEDED",
                "ScanDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(ScanScannedEvent event) {
        save(event.scanId().value(), FlowType.SCAN,
                "SCANNED", "SUCCEEDED",
                "ReturnDiscCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(ScanReturnedEvent event) {
        save(event.scanId().value(), FlowType.SCAN,
                "RETURNED", "SUCCEEDED",
                null, null, null,
                null, null);
    }

    // ========== TransportJob 流程事件 ==========

    @Subscribe
    public void on(TransportJobCreatedEvent event) {
        save(event.jobId().value(), FlowType.TRANSPORT_JOB,
                "CREATED", "SUCCEEDED",
                null, null, null,
                null, null);
    }

    @Subscribe
    public void on(TransportJobMoveToDriveEvent event) {
        save(event.jobId().value(), FlowType.TRANSPORT_JOB,
                "MOVE_TO_DRIVE", "SUCCEEDED",
                "MoveToDriveCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(TransportJobReturnToSlotEvent event) {
        save(event.jobId().value(), FlowType.TRANSPORT_JOB,
                "RETURN_TO_SLOT", "SUCCEEDED",
                "ReturnToSlotCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(TransportJobEjectEvent event) {
        save(event.jobId().value(), FlowType.TRANSPORT_JOB,
                "EJECT", "SUCCEEDED",
                "EjectCommand", "DISPATCHED", toJson(event),
                null, null);
    }

    @Subscribe
    public void on(TransportJobCompletedEvent event) {
        save(event.jobId().value(), FlowType.TRANSPORT_JOB,
                "COMPLETED", "SUCCEEDED",
                null, null, null,
                null, null);
    }

    @Subscribe
    public void on(TransportJobFailedEvent event) {
        save(event.jobId().value(), FlowType.TRANSPORT_JOB,
                "FAILED", event.retryable() ? "SUCCEEDED" : "FAILED",
                null, null, null,
                event.errorCode(), event.errorMessage());
    }

    // ========== 工具方法 ==========

    private void save(Long flowId, FlowType flowType,
                      String step, String stepStatus,
                      String commandName, String commandStatus, String commandParams,
                      String errorCode, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        processRecordRepository.save(flowId, flowType,
                step, stepStatus,
                commandName, commandStatus, commandParams,
                errorCode, errorMessage,
                now, now);
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("Failed to serialize event to JSON", e);
            return obj.toString();
        }
    }
}
