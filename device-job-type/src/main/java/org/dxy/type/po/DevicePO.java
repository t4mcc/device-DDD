package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 设备表 PO（写侧聚合表）：设备基础信息、转筒子实体、机械手子实体与执行权状态。
 * <p>字段按聚合/实体划分，读侧直接查本 PO 后在应用层组装 DTO。</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("device")
public class DevicePO {

    // ════════════════════════════════════════════════════════════
    // 设备基础信息
    // ════════════════════════════════════════════════════════════

    /** 设备ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 设备名称（展示用，不属于设备聚合） */
    private String deviceName;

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

    // ════════════════════════════════════════════════════════════
    // 转筒实体（Drum）：运行态 + 几何结构
    // ════════════════════════════════════════════════════════════

    /** 转筒运行状态：ROTATING / LOCKED */
    private String drumStatus;

    /** 当前对准机械手的列（0 基） */
    private Integer currentColumn;

    /** 转筒列数（圆周均分） */
    private Integer columns;

    /** 每列层数 */
    private Integer layers;

    /** 每层盘匣数 */
    private Integer magazines;

    /** 每个盘匣的槽位数（光盘位） */
    private Integer slotsPerMagazine;

    // ════════════════════════════════════════════════════════════
    // 机械手实体（RobotArm）：1 设备 1 机械手，按 deviceId 标识
    // ════════════════════════════════════════════════════════════

    /** 机械手状态：IDLE / CARRYING / FAULT ... */
    private String robotStatus;

    /** 机械手当前携带的光盘ID（null = 未持盘） */
    private Long robotCarryingDiscId;

    /** 机械手目标类型：DRIVE（光驱）/ SLOT（盘匣槽位），可空 */
    private String robotTargetType;

    /** 目标光驱ID（robotTargetType=DRIVE 时有效） */
    private Long robotTargetDriveId;

    /** 目标列（robotTargetType=SLOT 时有效） */
    private Integer robotTargetColumn;

    /** 目标层（robotTargetType=SLOT 时有效） */
    private Integer robotTargetLayer;

    /** 目标盘匣号（robotTargetType=SLOT 时有效） */
    private Integer robotTargetSlot;

    /** 目标盘位/盘匣内光盘序号（robotTargetType=SLOT 时有效） */
    private Integer robotTargetDiscIndex;

    // ════════════════════════════════════════════════════════════
    // 设备执行权与光驱配置
    // ════════════════════════════════════════════════════════════

    /** 持有设备执行权的任务ID（null = 空闲） */
    private Long lockOwnerTaskId;

    /** 光驱数量（来自型号配置） */
    private Integer drives;

    // ════════════════════════════════════════════════════════════
    // 审计字段
    // ════════════════════════════════════════════════════════════

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
