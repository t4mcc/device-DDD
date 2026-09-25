package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.EjectTrayUseCase;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

/**
 * 直接弹出光驱抽片（操作员/维护手动控制）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EjectTrayUseCaseImpl implements EjectTrayUseCase {

    private final DriveRepository driveRepository;
    private final EventBus eventBus;

    @Override
    public void execute(EjectTrayCommand command) {
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null) {
            throw new IllegalStateException("光驱不存在: " + command.driveId().value());
        }
        drive.ejectTray(command.taskId());
        driveRepository.save(drive);
        for (DomainEvent event : drive.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[EjectTray] tray ejected | driveId={}", command.driveId().value());
    }
}
