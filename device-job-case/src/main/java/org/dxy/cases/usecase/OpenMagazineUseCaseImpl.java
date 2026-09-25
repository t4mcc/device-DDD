package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.OpenMagazineUseCase;
import org.dxy.domain.command.magazine.OpenMagazineCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.port.repository.MagazineRepository;
import org.springframework.stereotype.Component;

/**
 * 直接拉开盘匣（操作员/维护手动控制）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenMagazineUseCaseImpl implements OpenMagazineUseCase {

    private final MagazineRepository magazineRepository;
    private final EventBus eventBus;

    @Override
    public void execute(OpenMagazineCommand command) {
        Magazine magazine = magazineRepository.getById(command.magazineId());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: " + command.magazineId().value());
        }
        magazine.open(command.taskId());
        magazineRepository.save(magazine);
        for (DomainEvent event : magazine.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[OpenMagazine] magazine opened | magazineId={}", command.magazineId().value());
    }
}
