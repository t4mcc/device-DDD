package org.dxy.application.process;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.scan.ScanDiscCommand;
import org.dxy.domain.command.transport.CreateTransportJobCommand;
import org.dxy.domain.event.scan.ScanResourcesAllocatedEvent;
import org.dxy.domain.event.scan.ScanScannedEvent;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.port.repository.ScanRepository;
import org.dxy.type.constant.JobType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScanManager {

    private final CommandDispatcher dispatcher;
    private final ScanRepository scanRepository;

    @Subscribe
    public void on(ScanResourcesAllocatedEvent event) {
        log.info("[ScanManager] 资源已分配 | scanId={}, discId={}, driveId={}",
                event.scanId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(CreateTransportJobCommand.builder()
                .source(Location.slot(0L))
                .target(Location.drive(event.driveId().value()))
                .jobType(JobType.SCAN_MOVE)
                .correlationId(event.scanId().value())
                .build());
    }

    @Subscribe
    @Transactional
    public void on(TransportJobCompletedEvent event) {
        Long correlationId = event.correlationId();
        if (correlationId == null) return;

        Scan scan = scanRepository.getById(ScanId.of(correlationId));
        if (scan == null) return;

        switch (event.jobType()) {
            case SCAN_MOVE -> {
                log.info("[ScanManager] 物理移盘完成 → 派发扫描 | scanId={}", correlationId);
                dispatcher.dispatch(ScanDiscCommand.builder()
                        .scanId(scan.getScanId())
                        .discId(scan.getDiscId())
                        .driveId(scan.getDriveId())
                        .build());
            }
            case SCAN_RETURN -> {
                log.info("[ScanManager] 物理还盘完成，流程结束 | scanId={}", correlationId);
            }
            default -> {}
        }
    }

    @Subscribe
    public void on(ScanScannedEvent event) {
        log.info("[ScanManager] 扫描已成功 → 派发还盘 | scanId={}", event.scanId().value());

        dispatcher.dispatch(CreateTransportJobCommand.builder()
                .source(Location.drive(event.driveId().value()))
                .target(Location.slot(0L))
                .jobType(JobType.SCAN_RETURN)
                .correlationId(event.scanId().value())
                .build());
    }
}
