package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/** 设备综合状态视图（注册/查询均返回此结构，前端据此渲染）。 */
@Builder
public record DeviceVO(
        /** 设备ID */
        Long deviceId,
        /** 设备 IP（PLC 通信地址） */
        String ip,
        /** 设备端口 */
        Integer port,
        /** 设备型号（PLC 上报，决定转筒默认配置） */
        String model,
        /** 设备状态：ONLINE / OFFLINE / ERROR */
        String status,
        /** 是否已激活（未激活不能下发任务） */
        Boolean activated,
        /** 转筒：配置 + 状态 */
        DrumVO drum,
        /** 光驱台账（状态、当前盘片、抽片状态） */
        List<DriveVO> drives,
        /** 机械手台账（状态、持盘、Z 位置） */
        RobotVO robot,
        /** 盘匣台账（列/层/开合状态/槽位占用） */
        List<MagazineVO> magazines
) {
}
