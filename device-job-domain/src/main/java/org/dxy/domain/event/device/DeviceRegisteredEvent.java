package org.dxy.domain.event.device;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;

/**
 * 领域事件：设备注册成功（model 为 PLC 上报的型号）
 */
@Builder
public record DeviceRegisteredEvent(
        /** 设备ID */
        DeviceId deviceId,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port,
        /** 设备型号（PLC 返回，决定 layout 默认配置） */
        DeviceModel model
) implements DomainEvent {
}
