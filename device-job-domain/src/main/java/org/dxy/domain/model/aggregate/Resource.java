package org.dxy.domain.model.aggregate;

import com.google.common.eventbus.EventBus;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.constant.ResourceStatus;
import org.dxy.domain.event.resource.*;
import org.dxy.domain.model.vo.ResourceId;
import org.dxy.domain.model.vo.TaskId;

/**
 * @ description: 资源聚合
 * @ author: dxy
 * @ createTime: 2026/1/24 23:37
 */
@Getter
@RequiredArgsConstructor
public class Resource {
    private ResourceId id;
    private ResourceStatus status;
    private TaskId currentTaskId;


    private final EventBus eventBus;

    /**
     * 占用资源
     */
    public void occupy(TaskId taskId) {
        if (taskId == null) {
            throw new IllegalArgumentException("占用资源失败：任务不能为空");
        }

        if (status == ResourceStatus.FAILED) {
            throw new IllegalStateException("占用资源失败：当前资源已处于故障状态");
        }

        if (status == ResourceStatus.OCCUPIED) {
            throw new IllegalStateException("占用资源失败：当前资源正在被使用");
        }

        this.status = ResourceStatus.OCCUPIED;
        this.currentTaskId = taskId;

        eventBus.post(new ResourceOccupiedEvent(id, taskId));
    }

    /**
     * 释放资源
     */
    public void release() {
        if (status != ResourceStatus.OCCUPIED) {
            throw new IllegalStateException("释放资源失败：当前资源并未被占用");
        }

        TaskId oldTaskId = this.currentTaskId;

        this.status = ResourceStatus.IDLE;
        this.currentTaskId = null;

        eventBus.post(new ResourceReleasedEvent(id, oldTaskId));
        eventBus.post(new ResourceBecameIdleEvent(id));
    }

    /**
     * 标记资源故障
     */
    public void fail(String reason) {
        if (status == ResourceStatus.FAILED) {
            return; // 幂等：已经是故障状态
        }

        this.status = ResourceStatus.FAILED;
        this.currentTaskId = null;

        eventBus.post(new ResourceFailedEvent(id, reason));
    }

    /**
     * 从故障中恢复
     */
    public void recover() {
        if (status != ResourceStatus.FAILED) {
            throw new IllegalStateException("资源恢复失败：当前资源不是故障状态");
        }

        this.status = ResourceStatus.IDLE;
        this.currentTaskId = null;

        eventBus.post(new ResourceRecoveredEvent(id));
        eventBus.post(new ResourceBecameIdleEvent(id));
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

//    public ResourceId getId() {
//        return id;
//    }
//
//    public TaskId getCurrentTaskId() {
//        return currentTaskId;
//    }
//
//    public ResourceStatus getStatus() {
//        return status;
//    }

}
