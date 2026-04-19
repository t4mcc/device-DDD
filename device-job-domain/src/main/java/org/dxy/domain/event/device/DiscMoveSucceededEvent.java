package org.dxy.domain.event.device;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.ProcessId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 移盘成功事件 - 设备层返回的事件
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record DiscMoveSucceededEvent(
        ProcessId processId,
        DiscId discId,
        DriveId driveId,
        String deviceMessage
) implements DomainEvent {
}