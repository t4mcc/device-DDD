package org.dxy.domain.model.aggregate;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnTaskStep;
import org.dxy.type.constant.TaskStatus;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/16 22:32
 */
@Slf4j
@Getter
public class BurnTask extends Aggregate {
    private TaskId taskId;
    private DriveId driveId;
    private DiscId discId;
    private BurnTaskStep taskStep;   // 当前处于哪个流程步骤（推荐使用）
    private String errorCode;
    private String errorReason;


    // ==================== 工厂方法 ====================

    public static BurnTask create(TaskId taskId) {
        BurnTask aggregate = new BurnTask();
        aggregate.taskId = taskId;   // 推荐使用值对象
        aggregate.taskStep = BurnTaskStep.INIT;
        return aggregate;
    }

    // ==================== 领域行为 ====================

    /**
     * 分配资源（光盘 + 光驱）
     */
    public void assignResources(DiscId discId, DriveId driveId) {
        if (this.taskStep != BurnTaskStep.INIT) {
            throw new IllegalStateException("当前任务步骤不允许分配资源，当前步骤: " + this.taskStep);
        }

        this.discId = discId;
        this.driveId = driveId;
        this.taskStep = BurnTaskStep.RESOURCES_ALLOCATED;
    }

    /**
     * 进入刻录阶段
     */
    public void toBurning() {
        if (this.taskStep != BurnTaskStep.RESOURCES_ALLOCATED && this.taskStep != BurnTaskStep.DISC_MOVED_IN) {
            throw new IllegalStateException("当前步骤不允许开始刻录，当前步骤: " + this.taskStep);
        }

        this.taskStep = BurnTaskStep.BURNING;
    }

    /**
     * 刻录完成
     */
    public void toBurned() {
        if (this.taskStep != BurnTaskStep.BURNING) {
            throw new IllegalStateException("当前步骤不允许完成刻录，当前步骤: " + this.taskStep);
        }

        this.taskStep = BurnTaskStep.BURNED;
    }

    /**
     * 进入还盘阶段
     */
    public void toReturning() {
        if (this.taskStep != BurnTaskStep.BURNED) {
            throw new IllegalStateException("当前步骤不允许进入还盘，当前步骤: " + this.taskStep);
        }

        this.taskStep = BurnTaskStep.RETURNING;
    }

    /**
     * 任务完成（还盘结束）
     */
    public void toCompleted() {
        if (this.taskStep != BurnTaskStep.RETURNING) {
            throw new IllegalStateException("当前步骤不允许完成任务，当前步骤: " + this.taskStep);
        }

        this.taskStep = BurnTaskStep.COMPLETED;
    }

    /**
     * 移盘失败
     */
    public void toMoveFailed(String reason) {
        if (isTerminalState()) {
            log.warn("任务已是最终状态，忽略移盘失败事件: taskId={}", this.getTaskId());
            return;
        }

        this.taskStep = BurnTaskStep.MOVE_IN_FAILED;
        this.errorReason = reason;

        log.error("刻录任务移盘失败: taskId={}, reason={}", this.getTaskId(), reason);
    }

    /**
     * 刻录失败
     */
    public void toBurnFailed(String reason) {
        if (isTerminalState()) {
            log.warn("任务已是最终状态，忽略刻录失败事件: taskId={}", this.getTaskId());
            return;
        }

        this.taskStep = BurnTaskStep.BURN_FAILED;
        this.errorReason = reason;

        log.error("刻录任务刻录失败: taskId={}, reason={}", this.getTaskId(), reason);
    }

    /**
     * 还盘失败
     */
    public void toReturnFailed(String reason) {
        if (isTerminalState()) {
            log.warn("任务已是最终状态，忽略还盘失败事件: taskId={}", this.getTaskId());
            return;
        }

        this.taskStep = BurnTaskStep.MOVE_OUT_FAILED;
        this.errorReason = reason;

        log.error("刻录任务还盘失败: taskId={}, reason={}", this.getTaskId(), reason);
    }


    private boolean isTerminalState() {
        return this.taskStep == BurnTaskStep.COMPLETED
                || this.taskStep == BurnTaskStep.FAILED
                || this.taskStep == BurnTaskStep.CANCELLED;
    }
}