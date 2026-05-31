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
 * @ createTime: 2026/1/28 22:39
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("task")
public class TaskPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;                 // 任务ID（数据库主键）

    /**
     * 任务名称
     */
    private String taskName;

    /**
     * 任务描述
     */
    private String taskDescription;

    /**
     * 任务类型
     * burn / move / clean / check / ...
     */
    private String taskType;

    /**
     * 任务状态
     * created / scheduled / assigned / running / success / failed / cancelled
     */
    private String status;

    /**
     * 分配的资源ID
     */
    private Long assignedResourceId;

    /**
     * 执行结果（如：SUCCESS / FAIL / PARTIAL_SUCCESS / JSON结果等）
     */
    private String result;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 当前步骤
     */
    private String step;

    /**
     * 步骤状态
     */
    private String stepStatus;

    /**
     * 设备ID
     */
    private Long deviceId;

    /**
     * 光盘ID
     */
    private Long discId;

    /**
     * 光驱ID
     */
    private Long driveId;

    /**
     * 已重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetryCount;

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
