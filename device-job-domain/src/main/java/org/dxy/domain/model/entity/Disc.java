package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.type.constant.ResourceStatus;

/**
 * @ description: 光盘实体 - 设备资源，非聚合
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
@Getter
public class Disc {
    
    private final DiscId discId;
    private final String discCode;
    private ResourceStatus status;
    private TaskId assignedTaskId;
    
    public Disc(DiscId discId, String discCode) {
        this.discId = discId;
        this.discCode = discCode;
        this.status = ResourceStatus.IDLE;
    }
    
    /**
     * 分配给任务
     */
    public void assignTo(TaskId taskId) {
        if (status != ResourceStatus.IDLE) {
            throw new IllegalStateException("光盘不是空闲状态，无法分配");
        }
        this.status = ResourceStatus.OCCUPIED;
        this.assignedTaskId = taskId;
    }
    
    /**
     * 释放资源
     */
    public void release() {
        this.status = ResourceStatus.IDLE;
        this.assignedTaskId = null;
    }
    
    /**
     * 标记故障
     */
    public void markFailed() {
        this.status = ResourceStatus.FAILED;
        this.assignedTaskId = null;
    }
    
    /**
     * 从故障中恢复
     */
    public void recover() {
        if (status != ResourceStatus.FAILED) {
            throw new IllegalStateException("光盘不是故障状态，无法恢复");
        }
        this.status = ResourceStatus.IDLE;
    }
    
    public boolean isIdle() {
        return status == ResourceStatus.IDLE;
    }
    
    public boolean isOccupied() {
        return status == ResourceStatus.OCCUPIED;
    }
    
    public boolean isFailed() {
        return status == ResourceStatus.FAILED;
    }
}