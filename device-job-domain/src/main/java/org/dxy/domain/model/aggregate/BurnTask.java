package org.dxy.domain.model.aggregate;

import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.burn.*;
import lombok.Getter;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnTaskStatus;
import org.dxy.type.constant.BurnTaskStep;
import org.dxy.type.constant.StepStatus;
import org.dxy.type.constant.TaskType;

@Getter
public class BurnTask extends Aggregate {

    private TaskId taskId;
    private DriveId driveId;
    private DiscId discId;

    private BurnTaskStep step;
    private StepStatus stepStatus;
    private BurnTaskStatus status;
    private TaskType taskType;
    private String errorCode;
    private String errorReason;

    // ==================== CREATE ====================

    public static BurnTask create(BurnTaskCreatedCommand command) {
        BurnTask agg = new BurnTask();
        agg.taskId = command.taskId();
        agg.driveId = null;
        agg.discId = null;
        agg.step = BurnTaskStep.INIT;
        agg.stepStatus = StepStatus.SUCCESS;
        agg.status = BurnTaskStatus.INIT;
        agg.taskType = TaskType.BURN;
        agg.errorCode = null;
        agg.errorReason = null;

        agg.addEvent(BurnTaskCreatedEvent.builder()
                .taskId(command.taskId())
                .build());

        return agg;
    }

    // ==================== COMMANDS ====================

    public void handle(ResourcesAllocatedCommand cmd) {
        ensureStep(BurnTaskStep.INIT);
        this.discId = cmd.discId();
        this.driveId = cmd.driveId();
        advanceTo(BurnTaskStep.RESOURCES_ALLOCATED, BurnTaskStatus.PENDING);

        addEvent(ResourcesAllocatedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    // ==================== MOVE IN ====================

    public void handle(DiscMoveStartedCommand cmd) {
        ensureStep(BurnTaskStep.RESOURCES_ALLOCATED);
        advanceTo(BurnTaskStep.MOVE_IN, BurnTaskStatus.RUNNING);

        addEvent(DiscMoveStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(DiscMoveSucceededCommand cmd) {
        ensureStep(BurnTaskStep.MOVE_IN);
        completeCurrentStep();

        addEvent(DiscMoveSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(DiscMoveFailedCommand cmd) {
        ensureStep(BurnTaskStep.MOVE_IN);
        markCurrentStepFailed(cmd.errorReason());

        addEvent(DiscMoveFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .errorCode(errorCode).errorReason(errorReason).build());
    }

    // ==================== BURN ====================

    public void handle(BurnStartedCommand cmd) {
        ensureStep(BurnTaskStep.MOVE_IN);
        advanceTo(BurnTaskStep.BURN, BurnTaskStatus.RUNNING);

        addEvent(BurnStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(BurnSucceededCommand cmd) {
        ensureStep(BurnTaskStep.BURN);
        completeCurrentStep();

        addEvent(BurnSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(BurnFailedCommand cmd) {
        ensureStep(BurnTaskStep.BURN);
        markCurrentStepFailed(cmd.errorReason());

        addEvent(BurnFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .errorCode(errorCode).errorReason(errorReason).build());
    }

    // ==================== MOVE OUT ====================

    public void handle(DiscReturnStartedCommand cmd) {
        ensureStep(BurnTaskStep.BURN);
        advanceTo(BurnTaskStep.MOVE_OUT, BurnTaskStatus.RUNNING);

        addEvent(DiscReturnStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(DiscReturnSucceededCommand cmd) {
        ensureStep(BurnTaskStep.MOVE_OUT);
        completeCurrentStep();
        this.status = BurnTaskStatus.SUCCESS; // 最后一步成功 → 任务成功

        addEvent(DiscReturnSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(DiscReturnFailedCommand cmd) {
        ensureStep(BurnTaskStep.MOVE_OUT);
        markCurrentStepFailed(cmd.errorReason());

        addEvent(DiscReturnFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .errorCode(errorCode).errorReason(errorReason).build());
    }

    // ==================== 一致性状态推进（核心收敛点） ====================

    /**
     * 推进到下一步：step 更新 + stepStatus 重置为 RUNNING
     */
    private void advanceTo(BurnTaskStep nextStep, BurnTaskStatus newStatus) {
        this.step = nextStep;
        this.stepStatus = StepStatus.RUNNING;
        this.status = newStatus;
    }

    /**
     * 当前步骤成功：stepStatus = SUCCESS（step 不推进，由下一个 Started handler 推进）
     */
    private void completeCurrentStep() {
        this.stepStatus = StepStatus.SUCCESS;
        // status 保持 RUNNING，只有整体完成或失败才改变
    }

    /**
     * 当前步骤失败：stepStatus = FAILED + status = FAILED（强制一致）
     */
    private void markCurrentStepFailed(String errorReason) {
        this.stepStatus = StepStatus.FAILED;
        this.status = BurnTaskStatus.FAILED; // 不可漂移
        this.errorReason = errorReason;
    }

    // ==================== 规则 ====================

    private void ensureStep(BurnTaskStep expected) {
        if (this.step != expected) {
            throw new IllegalStateException(
                    "非法状态流转，当前 step=" + step + "，期望=" + expected);
        }
    }


}