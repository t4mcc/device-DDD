package org.dxy.domain.model.vo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/19 23:23
 */
@Getter
@RequiredArgsConstructor
public class DeviceResult {
    private final boolean success;   // 是否成功
    private final String errorCode;  // 错误码，可为空
    private final String message;    // 错误描述，可为空

    // 成功静态工厂方法
    public static DeviceResult ok() {
        return new DeviceResult(true, null, null);
    }

    // 失败静态工厂方法
    public static DeviceResult fail(String errorCode, String message) {
        return new DeviceResult(false, errorCode, message);
    }
}
