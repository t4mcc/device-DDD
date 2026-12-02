package org.dxy.cases.process.handler;

import org.dxy.domain.model.vo.ProcessType;

/**
 * 设备回执处理器：按流程类型路由到对应业务管理器。
 */
public interface DeviceResultHandler {

    ProcessType processType();
}
