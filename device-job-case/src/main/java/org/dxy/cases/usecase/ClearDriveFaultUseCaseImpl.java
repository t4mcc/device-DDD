package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ClearDriveFaultUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.drive.ClearDriveFaultCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 清除光驱故障（FAULT → IDLE）。
 * <p>同步：硬件清障成功后才更新聚合状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClearDriveFaultUseCaseImpl implements ClearDriveFaultUseCase {

    private static final String ACTION = "清除光驱故障";

    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(ClearDriveFaultCommand command) {
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null) {
            return HardwareResults.notFound("光驱不存在: " + command.driveId().value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.clearDriveFault(command.driveId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | driveId={}, code={}, message={}",
                    ACTION, command.driveId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        drive.clearFault();
        driveRepository.save(drive);
        for (DomainEvent event : drive.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | driveId={}", ACTION, command.driveId().value());
        return DeviceResult.ok();
    }
}
