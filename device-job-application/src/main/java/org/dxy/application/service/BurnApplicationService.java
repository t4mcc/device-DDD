package org.dxy.application.service;

import com.google.common.eventbus.EventBus;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.BurnRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.service.BurnCoordinationService;
import org.dxy.type.constant.BurnStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class BurnApplicationService {

    private final BurnRepository burnRepository;
    private final BurnCoordinationService burnCoordinationService;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;
    private final TransactionTemplate transactionTemplate;

    public BurnApplicationService(BurnRepository burnRepository,
                                  BurnCoordinationService burnCoordinationService,
                                  IdGenerator idGenerator,
                                  EventBus eventBus,
                                  PlatformTransactionManager transactionManager) {
        this.burnRepository = burnRepository;
        this.burnCoordinationService = burnCoordinationService;
        this.idGenerator = idGenerator;
        this.eventBus = eventBus;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * 启动烧录流程。
     *
     * <p>资源获取是原子操作：disc + drive 要么同时成功（主事务提交），
     * 要么同时失败（主事务回滚，已分配的 disc 一并回滚），
     * 失败时在独立事务中记录 FAILED 流程。</p>
     *
     * <p>启动成功后发布 {@code BurnResourcesAllocatedEvent}，由
     * {@code BurnManager} 监听该事件路由下一步（移盘 → 刻录 → 还盘）。</p>
     */
    public Burn startBurn() {
        BurnId burnId = BurnId.of(idGenerator.generateId());

        try {
            return transactionTemplate.execute(status -> {
                BurnCoordinationService.BurnResult result = burnCoordinationService.startBurn(burnId);
                burnRepository.save(result.process());
                publishEvents(result);
                log.info("[Burn] 流程创建 | burnId={}", burnId.value());
                return result.process();
            });
        } catch (BurnCoordinationService.NoAvailableResourceException e) {
            log.warn("[Burn] 资源分配失败，流程回滚 | burnId={}, reason={}", burnId.value(), e.getMessage());
            return transactionTemplate.execute(status -> {
                Burn failed = Burn.builder()
                        .burnId(burnId)
                        .status(BurnStatus.FAILED)
                        .errorCode("NO_RESOURCE")
                        .errorReason(e.getMessage())
                        .build();
                burnRepository.save(failed);
                return failed;
            });
        }
    }

    private void publishEvents(BurnCoordinationService.BurnResult result) {
        List<DomainEvent> events = new ArrayList<>();
        events.addAll(result.process().pullEvents());
        events.addAll(result.disc().pullEvents());
        events.addAll(result.drive().pullEvents());

        List<DomainEvent> eventsCopy = new ArrayList<>(events);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventsCopy.forEach(eventBus::post);
            }
        });
    }

    public Burn getProcess(BurnId burnId) {
        return burnRepository.getById(burnId);
    }
}
