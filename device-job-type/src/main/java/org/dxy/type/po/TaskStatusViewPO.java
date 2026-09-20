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
 * 任务状态读模型视图。
 * <p>
 * 投影来源（UML 读模型投影）：
 * - DiscMoved → 更新任务步骤
 * - BurnStarted / ScanStarted / MigrationStarted → 任务执行中
 * - BurnCompleted / ScanCompleted / MigrationCompleted → 任务成功
 * - DiscReturned → 任务返回
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("task_status_view")
public class TaskStatusViewPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 任务ID */
    private Long taskId;

    /** 任务类型：BURN / SCAN / MIGRATE */
    private String taskType;

    /** 光盘ID */
    private Long discId;

    /** 当前所在光驱ID */
    private Long driveId;

    /** 业务来源（CreateTask 命令传入） */
    private String source;

    /** 目标位置（CreateTask 命令传入） */
    private String target;

    /** 任务状态：CREATED / PENDING / EXECUTING / COMPLETED / FAILED / CANCELLED */
    private String status;

    /** 当前步骤：INIT / ALLOCATING / MOVING / BURNING / SCANNING / MIGRATING / RETURNING / COMPLETED */
    private String currentStep;

    /** 执行结果（BurnCompleted / ScanCompleted / MigrationCompleted 写入） */
    private String result;

    /** 重试次数 */
    private Integer retryCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
