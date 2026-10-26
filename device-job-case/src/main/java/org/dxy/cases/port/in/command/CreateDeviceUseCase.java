package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 添加设备：设备 ID 已存在时失败；PLC 型号读取成功后按型号建档。
 */
public interface CreateDeviceUseCase {

    DeviceId execute(RegisterDeviceCommand command);
}
