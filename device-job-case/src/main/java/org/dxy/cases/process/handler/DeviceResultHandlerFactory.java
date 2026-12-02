package org.dxy.cases.process.handler;

import org.dxy.domain.model.vo.ProcessType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 设备回执处理器工厂：按流程类型选择 handler。
 */
@Component
public class DeviceResultHandlerFactory {

    private final Map<ProcessType, DeviceResultHandler> handlers = new EnumMap<>(ProcessType.class);

    public DeviceResultHandlerFactory(List<DeviceResultHandler> handlerList) {
        for (DeviceResultHandler handler : handlerList) {
            handlers.put(handler.processType(), handler);
        }
    }

    public DeviceResultHandler handler(ProcessType processType) {
        DeviceResultHandler handler = handlers.get(processType);
        if (handler == null) {
            throw new IllegalStateException("未注册流程处理器: " + processType);
        }
        return handler;
    }
}
