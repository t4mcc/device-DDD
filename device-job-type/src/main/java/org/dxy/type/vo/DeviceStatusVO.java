package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/** 设备综合状态视图（注册/查询均返回此结构，前端据此渲染） */
@Builder
public record DeviceStatusVO(
        Long deviceId,
        String ip,
        Integer port,
        String status,
        String drumStatus,
        Integer currentColumn,
        Long lockOwnerTaskId,
        DeviceLayoutVO layout,
        List<DriveStatusVO> drives,
        List<RobotStatusVO> robots,
        List<MagazineStatusVO> magazines
) {
}
