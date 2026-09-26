package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.PickDiscManualUseCase;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.PickDiscManualCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手从指定列/层抓取光盘（操作员/维护手动控制）。
 * <p>同步：先硬件抓取，成功后更新机械手携带状态，并用 {@link StateSyncPolicy}
 * 释放盘匣槽位、把光盘置为机械手携带（与 Saga 同一套台账同步）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PickDiscManualUseCaseImpl implements PickDiscManualUseCase {

    private static final String ACTION = "抓取光盘";

    private final RobotArmRepository robotArmRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(PickDiscManualCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        if (robot == null) {
            return HardwareResults.notFound("机械手不存在: " + command.robotId().value());
        }
        Integer column = command.column();
        Integer layer = command.layer();
        Integer slot = command.slot();
        Integer discIndex = command.discIndex();
        if (column == null || layer == null || slot == null || discIndex == null
                || column < 1 || layer < 1 || slot < 1 || discIndex < 1) {
            return DeviceResult.fail("INVALID_POSITION",
                    "非法列/层/盘匣/盘位: " + column + "/" + layer + "/" + slot + "/" + discIndex);
        }
        Disc disc = discRepository.findByPosition(column, layer, slot, discIndex);
        if (disc == null) {
            return DeviceResult.fail("NO_DISC",
                    "该盘位无光盘: 列" + column + " 层" + layer + " 匣" + slot + " 盘位" + discIndex);
        }
        if (!disc.isInLibrary()) {
            return DeviceResult.fail("DISC_NOT_IN_LIBRARY",
                    "该盘位光盘不在库: " + disc.getDiscCode() + "（状态 " + disc.getStatus() + "）");
        }
        DiscId discId = disc.getDiscId();
        DiscPosition source = disc.getCurrentLocation();

        DeviceResult result = HardwareResults.ensure(deviceExecution.pickDisc(command.robotId(), discId, source), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | robotId={}, discId={}, code={}, message={}",
                    ACTION, command.robotId().value(), discId.value(), result.getErrorCode(), result.getMessage());
            return result;
        }

        robot.pickDisc(command.taskId(), discId, source);
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }

        // 台账同步：释放盘匣槽位 + 光盘置为机械手携带
        Magazine magazine = source != null
                ? magazineRepository.getById(MagazineId.builder().value((long) source.slot()).build())
                : null;
        if (magazine != null) {
            stateSyncPolicy.onDiscPicked(command.taskId(), discId, magazine, source.discIndex());
        } else {
            disc.updateLocation(command.taskId(), DiscStatus.CARRIED, null, null);
            discRepository.save(disc);
        }
        log.info("[{}] 成功 | robotId={}, discId={}, source={}", ACTION,
                command.robotId().value(), discId.value(), source != null ? source.positionKey() : null);
        return DeviceResult.ok();
    }
}
