package org.dxy.type.event.device;

/**
 * @ description: 还盘成功事件 - 设备底层返回
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record DiscReturnSucceeded(
        Long processId,
        Long discId,
        String deviceMessage
) {
}
