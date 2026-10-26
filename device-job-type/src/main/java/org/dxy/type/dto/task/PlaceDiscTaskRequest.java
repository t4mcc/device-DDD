package org.dxy.type.dto.task;

import org.dxy.type.constant.LocationType;

/** PlaceDiscTaskRequest 任务请求：discId 可省略，默认使用机械手携带盘片。 */
public record PlaceDiscTaskRequest(
        Long deviceId,
        Long discId,
        Long driveId,
        LocationType targetType,
        Integer targetColumn,
        Integer targetLayer,
        Integer targetSlot,
        Integer targetDiscIndex
) {}
