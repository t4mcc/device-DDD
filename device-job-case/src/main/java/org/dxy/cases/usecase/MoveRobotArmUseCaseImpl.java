package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.MoveRobotArmUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.robot.MoveRobotArmCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.MotionTarget;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 机械手移动到目标盘匣（操作员/维护手动控制）。
 * <p>同步：硬件移动成功后才更新机械手位置并推事件。
 * 应用层只表达目标层/盘匣，Z 轴由设备型号标定在领域内解析。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveRobotArmUseCaseImpl implements MoveRobotArmUseCase {

    private static final String ACTION = "机械手移动";

    private final RobotArmRepository robotArmRepository;
    private final DeviceRepository deviceRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(MoveRobotArmCommand command) {
        if (command.deviceId() == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        RobotArm robot = robotArmRepository.getById(command.robotId());
        if (robot == null) {
            return HardwareResults.notFound("机械手不存在: " + command.robotId().value());
        }
        Device device = deviceRepository.load(command.deviceId());
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + command.deviceId().value());
        }
        Integer layer = command.layer();
        Integer slot = command.slot();
        if (layer == null || layer < 1) {
            return DeviceResult.fail("INVALID_LAYER", "非法层号: " + layer);
        }
        if (slot == null || slot < 1) {
            return DeviceResult.fail("INVALID_SLOT", "非法盘匣号: " + slot);
        }

        DeviceId deviceId = command.deviceId();
        MotionTarget motion = device.motionTo(CarryTarget.toSlot(deviceId, layer, slot));
        DeviceResult result = HardwareResults.ensure(
                deviceExecution.carryMove(command.robotId(), motion), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | robotId={}, layer={}, slot={}, code={}, message={}",
                    ACTION, command.robotId().value(), layer, slot, result.getErrorCode(), result.getMessage());
            return result;
        }
        robot.arriveAt(motion);
        robotArmRepository.save(robot);
        for (DomainEvent event : robot.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | robotId={}, layer={}, slot={}", ACTION, command.robotId().value(), layer, slot);
        return DeviceResult.ok();
    }
}
