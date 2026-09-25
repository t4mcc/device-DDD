package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.PlaceDiscManualUseCase;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.PlaceDiscManualCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手放置当前携带的光盘（操作员/维护手动控制）。
 * <p>同步：DRIVE 交盘到光驱；SLOT 按光盘原位归还。硬件成功后再更新机械手与
 * 光盘/盘匣/光驱台账（复用 {@link StateSyncPolicy}，与 Saga 同一套同步）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlaceDiscManualUseCaseImpl implements PlaceDiscManualUseCase {

    private static final String ACTION_DRIVE = "交盘到光驱";
    private static final String ACTION_SLOT = "归还盘匣";

    private final RobotArmRepository robotArmRepository;
    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;
    private final DeviceExecution deviceExecution;
    private final StateSyncPolicy stateSyncPolicy;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(PlaceDiscManualCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        if (robot == null) {
            return HardwareResults.notFound("机械手不存在: " + command.robotId().value());
        }
        DiscId discId = robot.getCarryingDiscId();
        if (discId == null) {
            return DeviceResult.fail("NO_DISC", "机械手未携带光盘");
        }
        Disc disc = discRepository.getById(discId);
        if (disc == null) {
            return HardwareResults.notFound("光盘不存在: " + discId.value());
        }
        boolean toDrive = command.targetType() == LocationType.DRIVE;
        String action = toDrive ? ACTION_DRIVE : ACTION_SLOT;
        Long targetRef = toDrive ? command.targetRef() : homeRef(disc);

        DeviceResult result = HardwareResults.ensure(
                deviceExecution.placeDisc(command.robotId(), discId, command.targetType(), targetRef), action);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | robotId={}, discId={}, code={}, message={}",
                    action, command.robotId().value(), discId.value(), result.getErrorCode(), result.getMessage());
            return result;
        }

        robot.placeDisc(command.taskId(), discId, command.targetType(), targetRef);
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }

        if (toDrive) {
            if (command.targetRef() == null) {
                return DeviceResult.fail("INVALID_TARGET", "未指定目标光驱");
            }
            stateSyncPolicy.onDiscPlacedToDrive(command.taskId(), discId,
                    DriveId.builder().value(command.targetRef()).build());
        } else {
            DiscPosition home = disc.getHomeLocation();
            Magazine magazine = magazineRepository.getById(MagazineId.builder().value((long) home.slot()).build());
            if (magazine != null) {
                stateSyncPolicy.onDiscReturned(command.taskId(), discId, magazine, home);
            } else {
                disc.updateLocation(command.taskId(), DiscStatus.IN_LIBRARY, home, null);
                discRepository.save(disc);
            }
        }
        log.info("[{}] 成功 | robotId={}, discId={}, targetRef={}", action,
                command.robotId().value(), discId.value(), targetRef);
        return DeviceResult.ok();
    }

    /** 归还盘匣时的硬件目标引用（与 Saga 一致：取原位匣内位置） */
    private Long homeRef(Disc disc) {
        DiscPosition home = disc.getHomeLocation();
        return home != null ? (long) home.discIndex() : null;
    }
}
