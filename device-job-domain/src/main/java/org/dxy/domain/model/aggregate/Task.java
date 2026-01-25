package org.dxy.domain.model.aggregate;

import lombok.Data;
import org.dxy.domain.model.vo.ResourceRequirement;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.constant.TaskStatus;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/24 23:37
 */
@Data
public class Task {
    private TaskId id;
    private TaskStatus status;

    /**
     * 本任务需要的资源
     * TODO: 后续可以根据任务类型 / 光盘类型 / 副本数 / RAID 策略 动态计算
     */
    public ResourceRequirement requiredResources() {
        return new ResourceRequirement(1, 1, 1);
    }

    /**
     * 开始执行任务（由调度器调用）
     */
    public void start() {
        if (status != TaskStatus.READY) {
            throw new IllegalStateException("任务状态不是 READY，不能开始执行，当前状态：" + status);
        }
        this.status = TaskStatus.RUNNING;

        // TODO: 这里调用设备执行服务 / 下发指令
    }

    /**
     * 标记任务完成
     */
    public void complete() {
        if (status != TaskStatus.RUNNING) {
            throw new IllegalStateException("只有 RUNNING 状态的任务才能完成，当前状态：" + status);
        }
        this.status = TaskStatus.COMPLETED;
    }

    /**
     * 标记任务失败
     */
    public void fail(String reason) {
        if (status != TaskStatus.RUNNING) {
            throw new IllegalStateException("只有 RUNNING 状态的任务才能失败，当前状态：" + status);
        }
        this.status = TaskStatus.FAILED;
        // TODO: 记录失败原因
    }

    /**
     * 标记任务进入等待资源状态
     */
    public void markWaiting() {
        if (status != TaskStatus.CREATED && status != TaskStatus.READY) {
            throw new IllegalStateException("当前状态不能进入 WAITING：" + status);
        }
        this.status = TaskStatus.WAITING;
    }

    /**
     * 标记任务为可调度状态
     */
    public void markReady() {
        if (status != TaskStatus.CREATED && status != TaskStatus.WAITING) {
            throw new IllegalStateException("当前状态不能进入 READY：" + status);
        }
        this.status = TaskStatus.READY;
    }

    /**
     * 取消任务
     */
    public void cancel() {
        if (status == TaskStatus.COMPLETED) {
            throw new IllegalStateException("已完成任务不能取消");
        }
        this.status = TaskStatus.CANCELED;
    }
}
