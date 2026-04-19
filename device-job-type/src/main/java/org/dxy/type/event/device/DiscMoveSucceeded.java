package org.dxy.type.event.device;

/**
 * @ description: 移盘成功事件 - 设备底层返回
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record DiscMoveSucceeded(
        Long processId,
        Long discId,
        Long driveId,
        String deviceMessage
) {
}
