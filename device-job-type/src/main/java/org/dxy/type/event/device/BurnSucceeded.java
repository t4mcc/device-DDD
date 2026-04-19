package org.dxy.type.event.device;

/**
 * @ description: 刻录成功事件 - 设备底层返回
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record BurnSucceeded(
        Long processId,
        Long taskId,
        Long driveId,
        String deviceMessage
) {
}
