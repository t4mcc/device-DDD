package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.MoveRobotArmUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.MoveRobotArmCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手 Z 轴移动到目标盘匣（操作员/维护手动控制）。
 * <p>同步：硬件移动成功后才更新机械手位置并推事件。
 * Z 换算：{@code z = layer * 100 + (slot - 1) * 10}
 * （层基准 100，同层 5 个盘匣依次 +10，与 UI 的盘匣粒度一致）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveRobotArmUseCaseImpl implements MoveRobotArmUseCase {

    private static final String ACTION = "机械手移动";
    private static final int Z_PER_LAYER = 100;
    private static final int Z_PER_MAGAZINE = 10;

    private final RobotArmRepository robotArmRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(MoveRobotArmCommand command) {
        RobotArm robot = robotArmRepository.getById(command.robotId());
        if (robot == null) {
            return HardwareResults.notFound("机械手不存在: " + command.robotId().value());
        }
        Integer layer = command.layer();
        Integer slot = command.slot();
        if (layer == null || layer < 1) {
            return DeviceResult.fail("INVALID_LAYER", "非法层号: " + layer);
        }
        if (slot == null || slot < 1) {
            return DeviceResult.fail("INVALID_SLOT", "非法盘匣号: " + slot);
        }
        Integer targetZ = layer * Z_PER_LAYER + (slot - 1) * Z_PER_MAGAZINE;

        DeviceResult result = HardwareResults.ensure(deviceExecution.carryMove(command.robotId(), targetZ), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | robotId={}, layer={}, slot={}, code={}, message={}",
                    ACTION, command.robotId().value(), layer, slot, result.getErrorCode(), result.getMessage());
            return result;
        }
        robot.arriveAt(targetZ);
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | robotId={}, layer={}, slot={}, z={}",
                ACTION, command.robotId().value(), layer, slot, targetZ);
        return DeviceResult.ok();
    }
}
