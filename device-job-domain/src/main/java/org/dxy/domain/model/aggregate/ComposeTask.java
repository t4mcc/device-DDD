package org.dxy.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.dxy.domain.event.compose.ComposeTaskCreatedEvent;
import org.dxy.domain.event.compose.DeviceAddedEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.constant.TaskStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * @deprecated 已合并到 {@link Task}，使用 Task.create(TaskCreatedCommand) + Task.addDevice() 代替
 */
@Deprecated
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComposeTask extends Aggregate {
    private TaskId taskId;
    private DeviceId deviceId;           // 单个设备ID
    private List<DriveId> driveIds;      // 多个光驱ID列表
    private List<DiscId> discIds;        // 多个光盘ID列表
    private TaskType taskType;           // 任务类型
    private TaskStatus status;           // 任务状态
    private String errorCode;            // 错误码
    private String errorReason;          // 错误原因

    // ================== 工厂方法 ==================

    /**
     * 创建一个新的综合任务
     *
     * @param taskId   任务ID
     * @param taskType 任务类型
     * @return 新创建的综合任务
     */
    public static ComposeTask create(TaskId taskId, TaskType taskType) {
        ComposeTask task = ComposeTask.builder()
                .taskId(taskId)
                .taskType(taskType)
                .status(TaskStatus.INIT)
                .driveIds(new ArrayList<>())
                .discIds(new ArrayList<>())
                .build();
        
        task.addEvent(ComposeTaskCreatedEvent.builder()
                .taskId(taskId)
                .taskType(taskType)
                .build());
        
        return task;
    }

    // ================== 领域行为 ==================

    /**
     * 为综合任务添加设备、光驱列表和光盘列表信息
     *
     * @param deviceId 设备ID（单个）
     * @param driveIds 光驱ID列表
     * @param discIds  光盘ID列表
     * @throws IllegalStateException 如果设备已添加或任务状态不允许修改
     * @throws IllegalArgumentException 如果参数为空或列表为空
     */
    public void addDevice(DeviceId deviceId, List<DriveId> driveIds, List<DiscId> discIds) {
        validateCanModify();
        
        if (this.deviceId != null) {
            throw new IllegalStateException("设备已添加，当前设备ID：" + this.deviceId);
        }
        
        if (deviceId == null) {
            throw new IllegalArgumentException("设备ID不能为空");
        }
        
        if (driveIds == null || driveIds.isEmpty()) {
            throw new IllegalArgumentException("光驱列表不能为空");
        }
        
        if (discIds == null || discIds.isEmpty()) {
            throw new IllegalArgumentException("光盘列表不能为空");
        }
        
        // 同时添加设备、光驱列表、光盘列表
        this.deviceId = deviceId;
        this.driveIds = new ArrayList<>(driveIds);
        this.discIds = new ArrayList<>(discIds);
        
        // 发布事件，包含所有添加的信息
        addEvent(DeviceAddedEvent.builder()
                .taskId(this.taskId)
                .deviceId(deviceId)
                .driveIds(this.driveIds)
                .discIds(this.discIds)
                .build());
    }

    /**
     * 记录任务执行错误
     *
     * @param errorCode   错误码
     * @param errorReason 错误原因
     */
    public void recordError(String errorCode, String errorReason) {
        this.errorCode = errorCode;
        this.errorReason = errorReason;
        this.status = TaskStatus.FAILED;
    }

    /**
     * 标记任务完成
     */
    public void complete() {
        validateAllResourcesExist();
        this.status = TaskStatus.COMPLETED;
    }

    /**
     * 检查是否所有资源都已完整（设备、光驱、光盘）
     *
     * @return 如果设备、光驱、光盘都已添加，返回 true
     */
    public boolean isFullyEquipped() {
        return this.deviceId != null && 
               this.driveIds != null && !this.driveIds.isEmpty() && 
               this.discIds != null && !this.discIds.isEmpty();
    }

    // ================== 校验方法 ==================

    /**
     * 校验任务状态是否允许修改
     */
    private void validateCanModify() {
        if (this.status != null && (this.status == TaskStatus.COMPLETED || this.status == TaskStatus.FAILED)) {
            throw new IllegalStateException("任务已结束，无法修改，当前状态：" + this.status);
        }
    }

    /**
     * 校验所有必要的资源是否都已存在
     */
    private void validateAllResourcesExist() {
        if (!isFullyEquipped()) {
            throw new IllegalStateException("必须先添加完整的设备、光驱列表、光盘列表信息");
        }
    }
}
