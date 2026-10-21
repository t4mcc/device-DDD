package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/** 设备综合状态视图（注册/查询均返回此结构，前端据此渲染） */
@Builder
public record DeviceStatusVO(
        /** 设备ID */
        Long deviceId,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port,
        /** 设备型号（PLC 上报，决定 layout 默认配置） */
        String model,
        /** 设备状态：ONLINE / OFFLINE / ERROR */
        String status,
        /** 是否已激活（未激活不能下发任务） */
        Boolean activated,
        /** 转筒状态：ROTATING（旋转中）、 LOCKED（静止锁定） */
        String drumStatus,
        /** 当前对准机械手的列（0 基） */
        Integer currentColumn,
        /** 持有设备执行权的任务ID（null = 空闲） */
        Long lockOwnerTaskId,
        /** 设备空间布局（列/层/盘匣/槽位/光驱数） */
        DeviceLayoutVO layout,
        /** 光驱台账（状态、当前盘片、抽片状态） */
        List<DriveStatusVO> drives,
        /** 机械手台账（状态、持盘、Z 位置） */
        List<RobotStatusVO> robots,
        /** 盘匣台账（列/层/开合状态/槽位占用） */
        List<MagazineStatusVO> magazines
) {
}
