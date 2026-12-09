package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.EjectTrayUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 弹出光驱抽片（操作员/维护手动控制）。
 * <p>同步：先下发硬件，成功后才落状态并推事件；失败返回失败结果（不落库、不推事件）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EjectTrayUseCaseImpl implements EjectTrayUseCase {

    private static final String ACTION = "弹出抽片";

    private final DriveRepository driveRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(EjectTrayCommand command) {
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null) {
            return HardwareResults.notFound("光驱不存在: " + command.driveId().value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.ejectTray(command.driveId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | driveId={}, code={}, message={}",
                    ACTION, command.driveId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        drive.ejectTray(command.taskId());
        driveRepository.save(drive);
        for (DomainEvent event : drive.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | driveId={}", ACTION, command.driveId().value());
        return DeviceResult.ok();
    }
}
