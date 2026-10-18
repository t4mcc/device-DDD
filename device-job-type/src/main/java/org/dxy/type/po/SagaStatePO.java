package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Saga 流程状态表（重启恢复用）。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("saga_state")
public class SagaStatePO {

    @TableId(type = IdType.INPUT)
    private Long taskId;

    private String taskType;

    private Long deviceId;
    private Long robotId;
    private Long discId;
    private Long driveId;

    /** "column,layer,slot,discIndex" */
    private String sourceLocation;
    /** "column,layer,slot,discIndex" */
    private String targetLocation;

    /** MOVE 计划类型：LOAD/MOVE/RETURN */
    private String planKind;
    /** 计划步骤（MoveStep 名称，逗号分隔） */
    private String planSteps;
    /** 下一步（MoveStep 名称） */
    private String nextStep;
    /** 执行中的步骤（非空表示崩溃时动作结果未知） */
    private String inFlightStep;
    /** 兼容其他 Saga 的 TransferStep */
    private String transferStep;

    private String status;
    private Integer retryCount;
    private String lastError;

    private LocalDateTime updateTime;
}
