package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ClearDriveFaultUseCase;
import org.dxy.domain.command.drive.ClearDriveFaultCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

/** 清除光驱故障（FAULT → IDLE）。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClearDriveFaultUseCaseImpl implements ClearDriveFaultUseCase {

    private final DriveRepository driveRepository;
    private final EventBus eventBus;

    @Override
    public void execute(ClearDriveFaultCommand command) {
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null) {
            throw new IllegalStateException("光驱不存在: " + command.driveId().value());
        }
        drive.clearFault();
        driveRepository.save(drive);
        for (DomainEvent event : drive.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[ClearDriveFault] drive fault cleared | driveId={}", command.driveId().value());
    }
}
