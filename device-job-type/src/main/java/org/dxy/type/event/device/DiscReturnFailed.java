package org.dxy.type.event.device;

/**
 * @ description: 还盘失败事件 - 设备底层返回
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record DiscReturnFailed(
        Long taskId,
        Long discId,
        String errorCode,
        String errorMessage
) {
}
