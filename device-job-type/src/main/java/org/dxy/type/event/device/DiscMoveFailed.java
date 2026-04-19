package org.dxy.type.event.device;

/**
 * @ description: 移盘失败事件 - 设备底层返回
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record DiscMoveFailed(
        Long processId,
        Long discId,
        Long driveId,
        String errorCode,
        String errorMessage
) {
}
