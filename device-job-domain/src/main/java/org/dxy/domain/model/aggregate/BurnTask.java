package org.dxy.domain.model.aggregate;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnTaskStatus;
import org.dxy.type.constant.BurnTaskStep;

@Slf4j
@Getter
public class BurnTask extends Aggregate {

    private TaskId taskId;
    private DriveId driveId;
    private DiscId discId;

    // 生命周期结果
    private BurnTaskStatus status;

    // 当前执行步骤
    private BurnTaskStep step;

    // 错误信息（统一收敛）
    private String errorCode;
    private String errorReason;

    // ==================== 工厂 ====================

    public static BurnTask create(TaskId taskId) {
        BurnTask task = new BurnTask();
        task.taskId = taskId;
        task.step = BurnTaskStep.INIT;
        task.status = BurnTaskStatus.INIT;
        return task;
    }

    // ==================== 领域行为 Command（我想做什么）====================

    public void assignResources(DiscId discId, DriveId driveId) {
        assertStatus(BurnTaskStatus.INIT);

        this.discId = discId;
        this.driveId = driveId;

        this.status = BurnTaskStatus.IN_PROGRESS;
        this.step = BurnTaskStep.WAITING_DISC;
    }

    public void complete() {
        assertStatus(BurnTaskStatus.IN_PROGRESS);

        this.status = BurnTaskStatus.COMPLETED;
        this.step = BurnTaskStep.COMPLETED;
    }

    public void fail(String reason) {
        if (isTerminal()) return;

        this.status = BurnTaskStatus.FAILED;
        this.errorReason = reason;
        this.step = BurnTaskStep.FAILED;
    }

    // ================= Event（已经发生什么） =================

    public void onDiscMovedIn() {
        assertStatus(BurnTaskStatus.IN_PROGRESS);
        this.step = BurnTaskStep.BURNING;
    }

    public void onBurnCompleted() {
        this.step = BurnTaskStep.VERIFYING;
    }

    public void onReturnCompleted() {
        this.step = BurnTaskStep.RETURNING;
    }

    // ================= Rule =================

    private void assertStatus(BurnTaskStatus expected) {
        if (this.status != expected) {
            throw new IllegalStateException(
                    "状态不允许操作: " + status + " -> " + expected
            );
        }
    }

    private boolean isTerminal() {
        return this.status == BurnTaskStatus.COMPLETED
                || this.status == BurnTaskStatus.FAILED;
    }
}