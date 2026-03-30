package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.ResourceStatus;

/**
 * @ description: 机械手实体 - 设备资源，非聚合
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
@Getter
public class Robot {
    
    private final RobotId robotId;
    private final String robotCode;
    private ResourceStatus status;
    private TaskId assignedTaskId;
    
    public Robot(RobotId robotId, String robotCode) {
        this.robotId = robotId;
        this.robotCode = robotCode;
        this.status = ResourceStatus.IDLE;
    }
    
    /**
     * 分配给任务
     */
    public void assignTo(TaskId taskId) {
        if (status != ResourceStatus.IDLE) {
            throw new IllegalStateException("机械手不是空闲状态，无法分配");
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
            throw new IllegalStateException("机械手不是故障状态，无法恢复");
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