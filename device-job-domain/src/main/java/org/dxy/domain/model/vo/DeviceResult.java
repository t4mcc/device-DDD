package org.dxy.domain.model.vo;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 设备动作执行结果。
 */
@Getter
@RequiredArgsConstructor
public class DeviceResult {
    private final boolean success;   // 是否成功
    private final String errorCode;  // 错误码，可为空
    private final String message;    // 错误描述，可为空
    /** 底层设备返回的光盘序列号（仅刻录等动作使用，可为空） */
    private final String serialNumber;

    public static DeviceResult ok() {
        return new DeviceResult(true, null, null, null);
    }

    /** 成功并携带底层分配的序列号。 */
    public static DeviceResult ok(String serialNumber) {
        return new DeviceResult(true, null, null, serialNumber);
    }

    public static DeviceResult fail(String errorCode, String message) {
        return new DeviceResult(false, errorCode, message, null);
    }
}
