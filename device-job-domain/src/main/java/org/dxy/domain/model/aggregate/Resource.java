package org.dxy.domain.model.aggregate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.resource.*;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.resource.*;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 资源聚合根
 * @ author: dxy
 * @ createTime: 2026/1/24 23:37
 */
@Getter
public class Resource {
    private ResourceId id;
    private ResourceStatus status;
    private TaskId currentTaskId;
    
    // 领域事件列表
    private List<DomainEvent> domainEvents = new ArrayList<>();

    /**
     * 占用资源
     */
    public void occupy(OccupyResourceCommand command) {
        if (command.taskId() == null) {
            throw new IllegalArgumentException("占用资源失败：任务不能为空");
        }

        if (status == ResourceStatus.FAILED) {
            throw new IllegalStateException("占用资源失败：当前资源已处于故障状态");
        }

        if (status == ResourceStatus.OCCUPIED) {
            throw new IllegalStateException("占用资源失败：当前资源正在被使用");
        }

        this.status = ResourceStatus.OCCUPIED;
        this.currentTaskId = command.taskId();

        addDomainEvent(ResourceOccupiedEvent.builder()
                .resourceId(id)
                .taskId(command.taskId())
                .build());
    }

    /**
     * 释放资源
     */
    public void release(ReleaseResourceCommand command) {
        if (status != ResourceStatus.OCCUPIED) {
            throw new IllegalStateException("释放资源失败：当前资源并未被占用");
        }

        TaskId oldTaskId = this.currentTaskId;

        this.status = ResourceStatus.IDLE;
        this.currentTaskId = null;

        addDomainEvent(ResourceReleasedEvent.builder()
                .resourceId(id)
                .taskId(oldTaskId)
                .build());
        addDomainEvent(ResourceBecameIdleEvent.builder()
                .resourceId(id)
                .build());
    }

    /**
     * 标记资源故障
     */
    public void fail(MarkResourceFailedCommand command) {
        if (status == ResourceStatus.FAILED) {
            return; // 幂等：已经是故障状态
        }

        this.status = ResourceStatus.FAILED;
        this.currentTaskId = null;

        addDomainEvent(ResourceFailedEvent.builder()
                .resourceId(id)
                .reason(command.failureReason())
                .build());
    }

    /**
     * 从故障中恢复
     */
    public void recover(RecoverResourceCommand command) {
        if (status != ResourceStatus.FAILED) {
            throw new IllegalStateException("资源恢复失败：当前资源不是故障状态");
        }

        this.status = ResourceStatus.IDLE;
        this.currentTaskId = null;

        addDomainEvent(ResourceRecoveredEvent.builder()
                .resourceId(id)
                .build());
        addDomainEvent(ResourceBecameIdleEvent.builder()
                .resourceId(id)
                .build());
    }

    // ================== 查询方法 ==================

    public boolean isIdle() {
        return status == ResourceStatus.IDLE;
    }

    public boolean isOccupied() {
        return status == ResourceStatus.OCCUPIED;
    }

    public boolean isFailed() {
        return status == ResourceStatus.FAILED;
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
}
