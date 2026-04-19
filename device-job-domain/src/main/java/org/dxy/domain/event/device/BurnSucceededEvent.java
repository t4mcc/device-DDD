package org.dxy.domain.event.device;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.ProcessId;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * @ description: 刻录成功事件 - 设备层返回的事件
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record BurnSucceededEvent(
        ProcessId processId,
        TaskId taskId,
        DriveId driveId,
        String deviceMessage
) implements DomainEvent {
}