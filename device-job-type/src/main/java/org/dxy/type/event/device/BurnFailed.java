package org.dxy.type.event.device;

/**
 * @ description: 刻录失败事件 - 设备底层返回
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record BurnFailed(
        Long processId,
        Long taskId,
        Long driveId,
        String errorCode,
        String errorMessage
) {
}
