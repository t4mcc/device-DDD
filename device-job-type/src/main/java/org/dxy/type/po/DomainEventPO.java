package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @description 事件持久化对象
 * @author dxy
 * @createTime 2026/1/28 23:00
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("domain_event")
public class DomainEventPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 事件类型
     */
    private String eventType;

    /**
     * 事件数据（JSON格式）
     */
    private String eventData;

    /**
     * 聚合根ID
     */
    private String aggregateId;

    /**
     * 聚合根类型
     */
    private String aggregateType;

    /**
     * 事件版本
     */
    private Integer version;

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