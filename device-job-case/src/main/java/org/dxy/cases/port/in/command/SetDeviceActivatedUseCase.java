package org.dxy.cases.port.in.command;

import org.dxy.domain.command.device.SetDeviceActivatedCommand;

/**
 * 用例接口：设置设备激活状态（激活/停用）。纯领域状态变更，无硬件调用。
 */
public interface SetDeviceActivatedUseCase {
    void execute(SetDeviceActivatedCommand command);
}
