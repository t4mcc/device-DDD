package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.command.resource.AssignResourceCommand;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.resource.ResourceAssignedEvent;
import org.dxy.domain.event.task.*;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.BurnStep;
import org.dxy.type.constant.TaskStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/16 22:32
 */
@Getter
public class BurnTaskAggregate extends Aggregate {
    private TaskId taskId;
    private TaskStatus taskStatus;
//    private BurnStep step;
    private DiscId discId;
    private DriveId driveId;


    public static BurnTaskAggregate create(
            TaskId taskId
    ){
        BurnTaskAggregate aggregate  = new BurnTaskAggregate();
        aggregate .taskId = taskId;
        aggregate.taskStatus = TaskStatus.INIT;
//        aggregate .step = BurnStep.INIT;
        return aggregate;
    }


    public void onDiscMoveSucceeded(DiscId discId, DriveId driveId) {
        // 1️⃣ 状态校验（非常关键，防止流程乱掉）
        if (this.taskStatus != TaskStatus.MOVING_DISC) {
            throw new IllegalStateException(
                    "当前状态不允许处理移盘成功: " + this.taskStatus
            );
        }

        // 2️⃣ 更新聚合内部状态
        this.discId = discId;
        this.driveId = driveId;

        this.taskStatus = TaskStatus.DISC_READY;
//        this.step = BurnStep.DISC_LOADED;

        // 3️⃣ 产生领域事件
        addDomainEvent(
                DiscPlacedIntoDriveEvent.builder()
                        .taskId(this.taskId)
                        .discId(discId)
                        .driveId(driveId)
                        .build()
        );
    }




    public void assignResource(AssignResourceCommand command) {
        DiscId discId = command.discId();
        DriveId driveId = command.driveId();
        // 1. 基础校验
        if (discId == null || driveId == null) {
            throw new IllegalArgumentException("分配资源失败：discId 或 driveId 不能为空");
        }

        // 2. 状态校验（只有待执行状态才能分配资源）
        if (this.taskStatus != TaskStatus.INIT) {
            throw new IllegalStateException("当前状态不允许分配资源: " + this.taskStatus);
        }

        // 3. 防止重复分配（幂等保护）
        if (Objects.equals(this.discId, discId) && Objects.equals(this.driveId, driveId)) {
            return; // 已分配相同资源 → 直接返回
        }

        if (this.discId != null || this.driveId != null) {
            throw new IllegalStateException("资源已分配且不一致");
        }

        // 4. 赋值
        this.discId = discId;
        this.driveId = driveId;

        // 5. 发布领域事件
        addDomainEvent(new ResourceAssignedEvent(taskId, discId, driveId));
    }

    public void markPicking() {

    }



    public void onDiscMoveFailed(DiscId discId, DriveId driveId, String reason, String s) {
    }

    public boolean canRetryMove() {
        return false;
    }

    public void startBurning() {

    }

    public void completeBurning() {
        // 1️⃣ 状态校验：只有在刻录中才允许完成
        if (this.taskStatus != TaskStatus.BURNING) {
            throw new IllegalStateException(
                    "当前状态不允许完成刻录: " + this.taskStatus
            );
        }

        // 2️⃣ 推进状态
        this.taskStatus = TaskStatus.COMPLETED;
//        this.step = BurnStep.BURN_COMPLETED;

        // 3️⃣ 产生领域事件
        addDomainEvent(
                BurnCompletedEvent.builder()
                        .taskId(this.taskId)
                        .discId(this.discId)
                        .driveId(this.driveId)
                        .build()
        );
    }

    public void failBurning(String reason) {
        this.taskStatus = TaskStatus.FAILED;
//        this.step = BurnStep.; // 如果你在 BurnStep 定义失败状态
        addDomainEvent(
                BurnFailedEvent.builder()
                        .taskId(this.taskId)
                        .discId(this.discId)
                        .driveId(this.driveId)
                        .reason(reason)
                        .build()
        );
    }

    public void startReturningDisc() {
    }

    public void completeReturningDisc() {
        
        
    }

    public void failReturningDisc(String message) {

    }
}
