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
public class BurnTaskAggregate {
    private TaskId taskId;
    private TaskStatus taskStatus;
    private BurnStep step;
    private DiscId discId;
    private DriveId driveId;


    private List<DomainEvent> domainEvents = new ArrayList<>();


    public static BurnTaskAggregate create(
            TaskId taskId
    ){
        BurnTaskAggregate aggregate  = new BurnTaskAggregate();
        aggregate .taskId = taskId;
        aggregate.taskStatus = TaskStatus.PENDING;
        aggregate .step = BurnStep.INIT;
//        aggregate .discId = discId;
//        aggregate .driveId = driveId;
//        aggregate.addDomainEvent(
//                BurnTaskCreatedEvent.builder()
//                        .taskId(taskId)
//                        .discId(discId)
//                        .driveId(driveId)
//                        .step(aggregate.step)
//                        .taskStatus(aggregate.taskStatus)
//                        .build()
//        );

        return aggregate;
    }


    /**
     * 添加领域事件
     */
    private void addDomainEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    /**
     * 获取并清空领域事件
     */
    public List<DomainEvent> pullDomainEvents() {
        List<DomainEvent> events = new ArrayList<>(this.domainEvents);
        this.domainEvents.clear();
        return events;
    }

    /**
     * 清空领域事件
     */
    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    /**
     * 开始刻录任务
     */
    public void start() {
        if (this.taskStatus != TaskStatus.PENDING) {
            throw new IllegalStateException("任务状态不正确，无法开始执行");
        }
        
        this.taskStatus = TaskStatus.RUNNING;
        this.step = BurnStep.FETCH_DISC;
        
//        addDomainEvent(new BurnTaskStartedEvent(taskId, step, taskStatus, discId, driveId));
    }

    /**
     * 移盘 - 取盘并放入光驱
     */
    public void moveDisc() {
        if (this.step != BurnStep.FETCH_DISC) {
            throw new IllegalStateException("当前步骤不正确，无法执行移盘操作");
        }
        
        this.step = BurnStep.LOAD_DISC;
        addDomainEvent(new DiscMoveSucceededEvent(taskId, step, discId, driveId));
    }

    /**
     * 开始刻录
     */
    public void startBurn() {
        if (this.step != BurnStep.LOAD_DISC) {
            throw new IllegalStateException("当前步骤不正确，无法开始刻录");
        }
        
        this.step = BurnStep.BURN;
        addDomainEvent(new BurnStartedEvent(taskId, step, discId, driveId));
    }

    /**
     * 刻录完成
     */
    public void burnCompleted() {
        if (this.step != BurnStep.BURN) {
            throw new IllegalStateException("当前步骤不正确，无法完成刻录");
        }
        
        this.step = BurnStep.VERIFY;
        addDomainEvent(new BurnCompletedEvent(taskId, step, discId, driveId));
    }

    /**
     * 校验完成
     */
    public void verifyCompleted() {
        if (this.step != BurnStep.VERIFY) {
            throw new IllegalStateException("当前步骤不正确，无法完成校验");
        }
        
        this.step = BurnStep.RETURN_DISC;
        addDomainEvent(new VerifyCompletedEvent(taskId, step, discId, driveId));
    }

    /**
     * 还盘
     */
    public void returnDisc() {
        if (this.step != BurnStep.RETURN_DISC) {
            throw new IllegalStateException("当前步骤不正确，无法执行还盘操作");
        }
        
        this.step = BurnStep.FINISHED;
        this.taskStatus = TaskStatus.SUCCESS;
        
        addDomainEvent(new DiscReturnedEvent(taskId, step, taskStatus, discId, driveId));
    }

    /**
     * 任务失败
     */
    public void markFailed(String errorCode, String message) {
        this.step = BurnStep.FAILED;
        this.taskStatus = TaskStatus.FAILED;
        
        addDomainEvent(new BurnTaskFailedEvent(taskId, step, taskStatus, discId, driveId, errorCode, message));
    }


    public void assignResource(AssignResourceCommand command) {
        DiscId discId = command.discId();
        DriveId driveId = command.driveId();
        // 1. 基础校验
        if (discId == null || driveId == null) {
            throw new IllegalArgumentException("分配资源失败：discId 或 driveId 不能为空");
        }

        // 2. 状态校验（只有待执行状态才能分配资源）
        if (this.taskStatus != TaskStatus.PENDING) {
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
}
