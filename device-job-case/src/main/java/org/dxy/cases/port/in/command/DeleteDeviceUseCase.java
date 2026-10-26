package org.dxy.cases.port.in.command;

import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 删除设备：设备空闲且无活动任务时清理设备级资源。
 */
public interface DeleteDeviceUseCase {

    void execute(DeviceId deviceId);
}
