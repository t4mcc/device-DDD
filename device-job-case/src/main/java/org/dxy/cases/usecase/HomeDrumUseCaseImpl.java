package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.HomeDrumUseCase;
import org.dxy.cases.support.HardwareResults;
import org.dxy.domain.command.device.HomeDrumCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.model.vo.DeviceResult;
import org.springframework.stereotype.Component;

/**
 * 转筒归位到默认列（维护/复位用）。
 * <p>同步：先把转筒转到 0 列，硬件成功后才更新聚合状态并推事件。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HomeDrumUseCaseImpl implements HomeDrumUseCase {

    private static final String ACTION = "转筒归位";
    private static final int HOME_COLUMN = 1;

    private final DeviceRepository deviceRepository;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    @Override
    public DeviceResult execute(HomeDrumCommand command) {
        DeviceId deviceId = command.deviceId();
        if (deviceId == null) {
            return HardwareResults.notFound("缺少设备ID");
        }
        Device device = deviceRepository.getById(deviceId);
        if (device == null) {
            return HardwareResults.notFound("设备不存在: " + deviceId.value());
        }
        DeviceResult result = HardwareResults.ensure(deviceExecution.rotateDrum(deviceId, HOME_COLUMN), ACTION);
        if (!result.isSuccess()) {
            log.warn("[{}] 硬件失败 | deviceId={}, code={}, message={}",
                    ACTION, deviceId.value(), result.getErrorCode(), result.getMessage());
            return result;
        }
        device.homeDrum(command.taskId());
        deviceRepository.save(device);
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
        log.info("[{}] 成功 | deviceId={}", ACTION, deviceId.value());
        return DeviceResult.ok();
    }
}
