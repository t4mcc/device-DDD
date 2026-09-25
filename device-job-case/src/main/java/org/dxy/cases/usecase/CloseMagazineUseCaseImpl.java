package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CloseMagazineUseCase;
import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.port.repository.MagazineRepository;
import org.springframework.stereotype.Component;

/**
 * 直接关闭盘匣（操作员/维护手动控制）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CloseMagazineUseCaseImpl implements CloseMagazineUseCase {

    private final MagazineRepository magazineRepository;
    private final EventBus eventBus;

    @Override
    public void execute(CloseMagazineCommand command) {
        Magazine magazine = magazineRepository.getById(command.magazineId());
        if (magazine == null) {
            throw new IllegalStateException("盘匣不存在: " + command.magazineId().value());
        }
        magazine.close(command.taskId());
        magazineRepository.save(magazine);
        for (DomainEvent event : magazine.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[CloseMagazine] magazine closed | magazineId={}", command.magazineId().value());
    }
}
