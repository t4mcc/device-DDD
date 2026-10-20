package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 设备表 PO（聚合表，设备/转筒权威状态与型号布局） */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("device")
public class DevicePO {

    /** 设备ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 设备 IP（PLC 通信地址） */
    private String ip;

    /** 设备端口 */
    private Integer port;

    /** 设备型号（注册时 PLC 上报，决定 layout 默认配置） */
    private String model;

    /** 设备状态：ONLINE / OFFLINE / ERROR */
    private String status;

    /** 是否已激活（未激活不能下发任务） */
    private Boolean activated;

    /** 转筒状态：ROTATING / LOCKED */
    private String drumStatus;

    /** 当前对准机械手的列（0 基） */
    private Integer currentColumn;

    // ── 机械手子实体（1 设备 1 机械手，按 deviceId 标识）──
    /** 机械手状态：IDLE / CARRYING / FAULT ... */
    private String robotStatus;
    /** 机械手当前携带光盘 */
    private Long robotCarryingDiscId;
    /** 机械手目标类型：DRIVE / SLOT（可空） */
    private String robotTargetType;
    private Long robotTargetDriveId;
    private Integer robotTargetColumn;
    private Integer robotTargetLayer;
    private Integer robotTargetSlot;
    private Integer robotTargetDiscIndex;

    /** 持有设备执行权的任务ID（null = 空闲） */
    private Long lockOwnerTaskId;

    /** 列数 */
    private Integer columns;

    /** 层数 */
    private Integer layers;

    /** 每层盘匣数 */
    private Integer magazines;

    /** 每个盘匣的槽位数 */
    private Integer slotsPerMagazine;

    /** 光驱数量（来自型号配置） */
    private Integer drives;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
