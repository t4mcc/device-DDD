package org.dxy.type.po;

/**
 * @ description: 统一 Saga 状态持久化对象
 * @ author: dxy
 * @ createTime: 2026/2/23 22:40
 */

import com.baomidou.mybatisplus.annotation.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * 统一 Saga 表 PO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("saga")
public class SagaPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联的任务ID
     */
    private Long taskId;
    
    /**
     * Saga 类型，例如 BURN_TASK、COPY_TASK
     */
    private String type;

    /**
     * saga 流程整体状态：PENDING, RUNNING, SUCCESS, FAILED
     */
    private String status;

    /**
     * 当前执行步骤：MOVE_DISC, BURN_DISC, RETURN_DISC
     */
    private String currentStep;

    /**
     * 当前步骤状态：PENDING, RUNNING, SUCCESS, FAILED
     */
    private String stepStatus;

    /**
     * 当前步骤重试次数
     */
    private Integer retryCount;

    /**
     * 最近一次错误信息
     */
    private String lastError;

    /**
     * 业务数据JSON（存储光盘ID、光驱ID等）
     */
    private String businessData;

    /**
     * 步骤执行状态JSON（记录各步骤完成情况）
     */
    private String stepStates;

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