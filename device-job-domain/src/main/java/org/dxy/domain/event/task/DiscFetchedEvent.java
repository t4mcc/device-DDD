package org.dxy.domain.event.task;

import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;

/**
 * @ description: 取盘完成事件
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public record DiscFetchedEvent(
        TaskId taskId,
        BurnStep step,
        DiscId discId,
        DriveId driveId
) {
}