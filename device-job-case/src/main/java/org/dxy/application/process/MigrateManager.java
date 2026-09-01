package org.dxy.application.process;

import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.handler.CommandDispatcher;
import org.dxy.domain.command.migrate.FetchDiscCommand;
import org.dxy.domain.command.migrate.MoveDiscCommand;
import org.dxy.domain.command.migrate.ReturnDiscCommand;
import org.dxy.domain.event.migrate.MigrateFetchedEvent;
import org.dxy.domain.event.migrate.MigrateMovedEvent;
import org.dxy.domain.event.migrate.MigrateResourcesAllocatedEvent;
import org.dxy.domain.event.migrate.MigrateReturnedEvent;
import org.dxy.domain.model.aggregate.Migrate;
import org.dxy.domain.model.entity.Policy;
import org.dxy.domain.port.repository.MigrateRepository;
import org.dxy.domain.port.repository.PolicyRepository;
import org.springframework.stereotype.Component;

/**
 * 回迁流程管理器（Process Manager）。
 *
 * <p>流程由应用层启动，本管理器监听 Migrate 聚合的流程事件，路由下一步命令：</p>
 *
 * <pre>
 * 资源已分配 → 移盘 → 回迁 → 还盘（可选，由策略决定）→ 流程结束
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MigrateManager {

    private final CommandDispatcher dispatcher;
    private final MigrateRepository migrateRepository;
    private final PolicyRepository policyRepository;

    /**
     * 资源已分配 → 派发移盘
     */
    @Subscribe
    public void on(MigrateResourcesAllocatedEvent event) {
        log.info("[MigrateManager] 资源已分配 | migrateId={}, discId={}, driveId={}",
                event.migrateId().value(), event.discId().value(), event.driveId().value());

        dispatcher.dispatch(MoveDiscCommand.builder()
                .migrateId(event.migrateId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 移盘已成功 → 派发回迁
     */
    @Subscribe
    public void on(MigrateMovedEvent event) {
        log.info("[MigrateManager] 移盘已成功 | migrateId={}", event.migrateId().value());

        dispatcher.dispatch(FetchDiscCommand.builder()
                .migrateId(event.migrateId())
                .discId(event.discId())
                .driveId(event.driveId())
                .build());
    }

    /**
     * 回迁已成功 → 根据策略决定是否还盘
     */
    @Subscribe
    public void on(MigrateFetchedEvent event) {
        log.info("[MigrateManager] 回迁已成功 | migrateId={}", event.migrateId().value());

        Migrate migrate = migrateRepository.getById(event.migrateId());
        Policy policy = policyRepository.getById(migrate.getPolicyId());
        
        if (policy.isReturnAfterMigrate()) {
            log.info("[MigrateManager] 策略决定还盘 | migrateId={}", event.migrateId().value());
            dispatcher.dispatch(ReturnDiscCommand.builder()
                    .migrateId(event.migrateId())
                    .discId(event.discId())
                    .driveId(event.driveId())
                    .build());
        } else {
            log.info("[MigrateManager] 策略决定不还盘，流程结束 | migrateId={}", event.migrateId().value());
            migrate.finish();
            migrateRepository.update(migrate);
        }
    }

    /**
     * 还盘已完成 → 流程结束
     */
    @Subscribe
    public void on(MigrateReturnedEvent event) {
        log.info("[MigrateManager] 还盘已完成，流程结束 | migrateId={}", event.migrateId().value());
    }
}
