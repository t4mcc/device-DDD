package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceProvisionPort;
import org.springframework.stereotype.Component;

/**
 * 注册设备：
 * <ol>
 *   <li>向 PLC 读取本机记录的型号；</li>
 *   <li>把型号交给基础设施层（{@link DeviceProvisionPort}），由其按型号默认配置建立全部档案；</li>
 *   <li>发布建档产生的领域事件。</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDeviceUseCaseImpl implements RegisterDeviceUseCase {

    private static final DeviceId DEFAULT_DEVICE = DeviceId.builder().value(1L).build();

    private final DeviceExecution deviceExecution;
    private final DeviceProvisionPort deviceProvisionPort;
    private final EventBus eventBus;

    @Override
    public void execute(RegisterDeviceCommand command) {
        DeviceId deviceId = command.deviceId() != null ? command.deviceId() : DEFAULT_DEVICE;

        // 1. PLC 记录的型号（编码）→ 型号枚举
        String modelCode = deviceExecution.readDeviceModel(command.ip(), command.port());
        DeviceModel model = DeviceModel.fromCode(modelCode);

        // 2. 型号交给基础设施层建档（型号→默认配置→各表持久化）
        Device device = deviceProvisionPort.provision(deviceId.value(), command.ip(), command.port(), model);

        // 3. 发布事件（读模型投影等）
        publish(device);

        log.info("[注册设备] 完成 | deviceId={}, model={}", deviceId.value(), model.getCode());
    }

    private void publish(Device device) {
        for (DomainEvent event : device.pullEvents()) {
            eventBus.post(event);
        }
    }
}
