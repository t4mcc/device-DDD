package org.dxy.application.process;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.burn.BurnDiscCommand;
import org.dxy.domain.command.transport.CreateTransportJobCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.burn.BurnBurnedEvent;
import org.dxy.domain.event.burn.BurnMovedEvent;
import org.dxy.domain.event.burn.BurnResourcesAllocatedEvent;
import org.dxy.domain.event.burn.BurnReturnedEvent;
import org.dxy.domain.event.transport.TransportJobCompletedEvent;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.type.constant.JobType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BurnManager {

    private final CommandDispatcher dispatcher;
    private final BurnRepository burnRepository;
    private final EventBus eventBus;

    @Subscribe
    public void on(BurnResourcesAllocatedEvent event) {
        log.info("[BurnManager] 资源已分配 | burnId={}, discId={}, driveId={}",
                event.burnId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(CreateTransportJobCommand.builder()
                .source(Location.slot(0L))
                .target(Location.drive(event.driveId().value()))
                .jobType(JobType.BURN_MOVE)
                .correlationId(event.burnId().value())
                .build());
    }

    @Subscribe
    @Transactional
    public void on(TransportJobCompletedEvent event) {
        Long correlationId = event.correlationId();
        if (correlationId == null) return;

        Burn burn = burnRepository.getById(BurnId.of(correlationId));
        if (burn == null) return;

        switch (event.jobType()) {
            case BURN_MOVE -> {
                log.info("[BurnManager] 物理移盘完成 → 推进 Burn | burnId={}", correlationId);
                burn.move();
                burnRepository.update(burn);
                dispatcher.dispatch(BurnDiscCommand.builder()
                        .burnId(burn.getBurnId())
                        .discId(burn.getDiscId())
                        .driveId(burn.getDriveId())
                        .build());
            }
            case BURN_RETURN -> {
                log.info("[BurnManager] 物理还盘完成 → 推进 Burn | burnId={}", correlationId);
                burn.returnDisc();
                burnRepository.update(burn);
            }
            default -> {}
        }
    }

    @Subscribe
    public void on(BurnMovedEvent event) {
        log.info("[BurnManager] Burn 已推进到 MOVED | burnId={}", event.burnId().value());
    }

    @Subscribe
    public void on(BurnBurnedEvent event) {
        log.info("[BurnManager] 刻录已成功 → 派发还盘 | burnId={}", event.burnId().value());

        dispatcher.dispatch(CreateTransportJobCommand.builder()
                .source(Location.drive(event.driveId().value()))
                .target(Location.slot(0L))
                .jobType(JobType.BURN_RETURN)
                .correlationId(event.burnId().value())
                .build());
    }

    @Subscribe
    public void on(BurnReturnedEvent event) {
        log.info("[BurnManager] 流程结束 | burnId={}", event.burnId().value());
    }
}
