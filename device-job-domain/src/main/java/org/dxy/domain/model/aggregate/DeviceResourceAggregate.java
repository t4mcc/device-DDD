package org.dxy.domain.model.aggregate;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import org.dxy.domain.command.resource.*;
import org.dxy.type.constant.ResourceStatus;
import org.dxy.type.constant.ResourceType;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.resource.*;
import org.dxy.domain.model.entity.Disc;
import org.dxy.domain.model.entity.Drive;
import org.dxy.domain.model.entity.Robot;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.domain.model.vo.TaskId;

import java.util.ArrayList;
import java.util.List;

/**
 * @ description: 资源聚合根
 * @ author: dxy
 * @ createTime: 2026/1/24 23:37
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceResourceAggregate {
    private ResourceId id;
    private DeviceId deviceId;
    private ResourceType resourceType;
    private String resourceCode;
    private ResourceStatus status;
    private TaskId currentTaskId;

    private Drive drive;
    private Disc disc;
    private Robot robot;
    
    // 领域事件列表
    @JsonIgnore
    private List<DomainEvent> domainEvents = new ArrayList<>();

    /**
     * 注册资源
     */
    public static DeviceResourceAggregate register(ResourceId resourceId,RegisterResourceCommand command) {
        DeviceResourceAggregate deviceResourceAggregate = new DeviceResourceAggregate();
        deviceResourceAggregate.id = resourceId;
        deviceResourceAggregate.resourceType = command.resourceType();
        deviceResourceAggregate.status = ResourceStatus.IDLE; // 新注册的资源默认为空闲状态
        
        // 发布资源注册事件
        deviceResourceAggregate.addDomainEvent(ResourceRegisteredEvent.builder()
                .resourceId(deviceResourceAggregate.id)
                .resourceType(command.resourceType())
                .build());
        
        return deviceResourceAggregate;
    }


    void assignTo(TaskId taskId) {
        drive.assignTo(taskId);
        disc.assignTo(taskId);
        robot.assignTo(taskId);
    }
    
    /**
     * 移除资源
     */
    public void remove(RemoveResourceCommand command) {
        if (status == ResourceStatus.OCCUPIED) {
            throw new IllegalStateException("资源移除失败：当前资源正在被使用，无法移除");
        }
        
        // 发布资源移除事件
        addDomainEvent(ResourceRemovedEvent.builder()
                .resourceId(this.id)
                .build());
    }
    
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
