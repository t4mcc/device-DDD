package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/28 22:31
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("resource")
public class ResourcePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;                 // 数据库主键

    /**
     * 资源编码
     */
    private String resourceCode;

    private Long deviceId;

    private String deviceCode;

    /**
     * 资源类型
     * drive：光驱
     * robot 机械手
     * disc 光盘
     */
    private String resourceType;

    /**
     * 资源类型
     * idle：空闲
     * busy 工作
     * offline 离线
     */
    private String status;

    /**
     * 当前占用的任务ID
     */
    private Long currentTaskId;

    private String metadataJson;

    /** 创建人 */
    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除标识 0-未删除 1-已删除 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;

}
