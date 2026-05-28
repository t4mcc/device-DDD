package org.dxy.domain.event.compose;

import lombok.Builder;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

import java.util.List;

/**
 * @ description: 设备添加事件 - 当设备、光驱列表、光盘列表信息添加到综合任务时触发
 * @ author: dxy
 */
@Builder
public record DeviceAddedEvent(
        TaskId taskId,
        DeviceId deviceId,           // 单个设备ID
        List<DriveId> driveIds,      // 多个光驱ID列表
        List<DiscId> discIds         // 多个光盘ID列表
) implements DomainEvent {
}