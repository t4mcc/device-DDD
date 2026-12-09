package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CloseMagazineUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 直接关闭盘匣（操作员/维护手动控制）。
 * <p>同步：硬件成功后才更新盘匣状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CloseMagazineUseCaseImpl implements CloseMagazineUseCase {

    private static final String ACTION = "关闭盘匣";

    private final MagazineRepository magazineRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(CloseMagazineCommand command) {
        Magazine magazine = magazineRepository.getById(command.magazineId());
        if (magazine == null) {
            return HardwareResults.notFound("盘匣不存在: " + command.magazineId().value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.closeMagazine(command.magazineId()), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | magazineId={}, code={}, message={}",
                    ACTION, command.magazineId().value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        magazine.close(command.taskId());
        magazineRepository.save(magazine);
        for (DomainEvent event : magazine.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | magazineId={}", ACTION, command.magazineId().value());
        return DeviceResult.ok();
    }
}
