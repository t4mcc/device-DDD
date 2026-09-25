package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.DeviceLayout;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DeviceSeedPort;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.springframework.stereotype.Component;

/**
 * 注册设备：创建设备聚合，并按 driveCount 初始化默认光驱与机械手。
 * <p>默认布局：6 列 × 15 层 × 5 盘匣 × 12 盘、4 光驱、1 机械手；
 * seedResources=true 时按布局播种盘匣与光盘台账。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDeviceUseCaseImpl implements RegisterDeviceUseCase {

    private static final DeviceId DEFAULT_DEVICE = DeviceId.builder().value(1L).build();
    private static final RobotId DEFAULT_ROBOT = RobotId.builder().value(1L).build();
    private static final int DEFAULT_DRIVE_COUNT = 4;

    private final DeviceRepository deviceRepository;
    private final RobotArmRepository robotArmRepository;
    private final DriveRepository driveRepository;
    private final DeviceSeedPort deviceSeedPort;
    private final EventBus eventBus;

    @Override
    public void execute(RegisterDeviceCommand command) {
        DeviceId deviceId = command.deviceId() != null ? command.deviceId() : DEFAULT_DEVICE;

        Device device = Device.register(deviceId, command.ip(), command.port());
        deviceRepository.save(device);
        publish(device);

        // 默认机械手
        RobotArm robot = robotArmRepository.getById(DEFAULT_ROBOT);
        if (robot == null) {
            robot = RobotArm.create(DEFAULT_ROBOT);
        }
        robotArmRepository.save(robot);

        // 默认光驱
        int driveCount = command.driveCount() != null && command.driveCount() > 0
                ? command.driveCount() : DEFAULT_DRIVE_COUNT;
        for (int i = 1; i <= driveCount; i++) {
            DriveId driveId = DriveId.builder().value((long) i).build();
            if (driveRepository.getById(driveId) == null) {
                driveRepository.save(Drive.create(driveId, deviceId.value()));
            }
        }

        // 按布局播种盘匣与光盘台账（默认开启）
        if (!Boolean.FALSE.equals(command.seedResources())) {
            DeviceLayout layout = device.getLayout();
            deviceSeedPort.seedMagazinesAndDiscs(deviceId.value(),
                    layout.columns(), layout.layers(), layout.magazines(), layout.slotsPerMagazine());
        }

        log.info("[RegisterDevice] device registered | deviceId={}, driveCount={}", deviceId.value(), driveCount);
    }

    private void publish(Device device) {
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
    }
}
