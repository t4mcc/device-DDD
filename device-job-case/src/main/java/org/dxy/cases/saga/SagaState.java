package org.dxy.cases.saga;

import lombok.Builder;
import lombok.Data;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.service.MovePlan;
import org.dxy.domain.service.MoveStep;
import org.dxy.type.constant.TaskType;

/**
 * 单个任务的流程实例状态（事件驱动 Saga 的上下文）。
 */
@Data
@Builder
public class SagaState {

    private TaskId taskId;
    private TaskType taskType;
    private DeviceId deviceId;
    private RobotId robotId;
    private DiscId discId;
    private DriveId driveId;
    private DiscPosition sourceLocation;
    private DiscPosition homeLocation;
    private TransferStep step;
    /** 移盘计划（MOVE 任务由 DiscMovePlanner 生成，应用层按步骤执行）。 */
    private MovePlan movePlan;
    /** 下一步待执行步骤（持久化游标，重启恢复用）。 */
    private MoveStep nextStep;
    /** 执行中的步骤；非空表示动作结果未知（崩溃恢复时转人工）。 */
    private MoveStep inFlightStep;
    private SagaStatus status;
    private int retryCount;
    private String lastError;
}
