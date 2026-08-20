package org.dxy.application.service;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.BurnProcessRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.service.BurnCoordinationService;
import org.dxy.type.constant.ProcessStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BurnProcessApplicationService {

    private final BurnProcessRepository burnProcessRepository;
    private final BurnCoordinationService burnCoordinationService;
    private final IdGenerator idGenerator;
    private final EventBus eventBus;

    @Transactional
    public BurnProcess startProcess() {
        ProcessId processId = ProcessId.of(idGenerator.generateId());

        BurnCoordinationService.BurnResult result = burnCoordinationService.startBurn(processId);
        if (result == null) {
            BurnProcess failed = BurnProcess.load(processId, null, ProcessStatus.FAILED,
                    null, null, "NO_RESOURCE", "no available disc or drive");
            burnProcessRepository.save(failed);
            return failed;
        }

        burnProcessRepository.save(result.process());

        // 收集并发布领域事件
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

        log.info("[BurnProcess] 流程创建 | processId={}", processId.value());

        return result.process();
    }

    public BurnProcess getProcess(ProcessId processId) {
        return burnProcessRepository.getById(processId);
    }
}
