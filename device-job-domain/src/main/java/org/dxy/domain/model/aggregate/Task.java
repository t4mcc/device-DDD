package org.dxy.domain.model.aggregate;

import org.dxy.domain.command.burn.*;
import org.dxy.domain.event.burn.*;
import org.dxy.domain.event.compose.ComposeTaskCreatedEvent;
import org.dxy.domain.event.compose.DeviceAddedEvent;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.*;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class Task extends Aggregate {

    private TaskId taskId;
    private TaskType taskType;
    private TaskStep step;
    private StepStatus stepStatus;
    private TaskStatus status;

    // 单盘操作资源
    private DriveId driveId;
    private DiscId discId;

    // 综合任务资源
    private DeviceId deviceId;
    private List<DriveId> driveIds;
    private List<DiscId> discIds;

    private String errorCode;
    private String errorReason;

    // ==================== CREATE ====================

    public static Task create(TaskCreatedCommand command) {
        Task agg = new Task();
        agg.taskId = command.taskId();
        agg.taskType = command.taskType();
        agg.step = TaskStep.INIT;
        agg.stepStatus = StepStatus.SUCCESS;
        agg.status = TaskStatus.INIT;
        agg.driveIds = new ArrayList<>();
        agg.discIds = new ArrayList<>();

        if (agg.taskType == TaskType.COMPOSITE) {
            agg.addEvent(ComposeTaskCreatedEvent.builder()
                    .taskId(command.taskId())
                    .taskType(agg.taskType)
                    .build());
        } else {
            agg.addEvent(TaskCreatedEvent.builder()
                    .taskId(command.taskId())
                    .taskType(agg.taskType)
                    .build());
        }

        return agg;
    }

    // ==================== RESOURCE ALLOCATION ====================

    public void handle(ResourcesAllocatedCommand cmd) {
        ensureStep(TaskStep.INIT);
        this.discId = cmd.discId();
        this.driveId = cmd.driveId();
        advanceTo(TaskStep.RESOURCES_ALLOCATED, TaskStatus.READY);

        addEvent(ResourcesAllocatedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType)
                .build());
    }

    // ==================== MOVE IN ====================

    public void handle(DiscMoveStartedCommand cmd) {
        ensureStep(TaskStep.RESOURCES_ALLOCATED);
        advanceTo(TaskStep.MOVE_IN, TaskStatus.RUNNING);

        addEvent(DiscMoveStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId).build());
    }

    public void handle(DiscMoveSucceededCommand cmd) {
        ensureStep(TaskStep.MOVE_IN);
        completeCurrentStep();

        addEvent(DiscMoveSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(DiscMoveFailedCommand cmd) {
        ensureStep(TaskStep.MOVE_IN);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());

        addEvent(DiscMoveFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .errorCode(cmd.errorCode()).errorReason(errorReason).build());
    }

    // ==================== BURN ====================

    public void handle(BurnStartedCommand cmd) {
        ensureStep(TaskStep.MOVE_IN);
        advanceTo(TaskStep.BURN, TaskStatus.RUNNING);

        addEvent(BurnStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(BurnSucceededCommand cmd) {
        ensureStep(TaskStep.BURN);
        completeCurrentStep();

        addEvent(BurnSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(BurnFailedCommand cmd) {
        ensureStep(TaskStep.BURN);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());

        addEvent(BurnFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode()).errorReason(errorReason).build());
    }

    // ==================== MIGRATE (回迁) ====================

    public void handle(MigrateStartedCommand cmd) {
        ensureStep(TaskStep.BURN);
        advanceTo(TaskStep.MIGRATE, TaskStatus.RUNNING);

        addEvent(MigrateStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(MigrateSucceededCommand cmd) {
        ensureStep(TaskStep.MIGRATE);
        completeCurrentStep();

        addEvent(MigrateSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(MigrateFailedCommand cmd) {
        ensureStep(TaskStep.MIGRATE);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());

        addEvent(MigrateFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode()).errorReason(errorReason).build());
    }

    // ==================== CLEAN (清理) ====================

    public void handle(CleanStartedCommand cmd) {
        ensureStep(TaskStep.RESOURCES_ALLOCATED);
        advanceTo(TaskStep.CLEAN, TaskStatus.RUNNING);

        addEvent(CleanStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(CleanSucceededCommand cmd) {
        ensureStep(TaskStep.CLEAN);
        completeCurrentStep();
        this.status = TaskStatus.COMPLETED;

        addEvent(CleanSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(CleanFailedCommand cmd) {
        ensureStep(TaskStep.CLEAN);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());

        addEvent(CleanFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode()).errorReason(errorReason).build());
    }

    // ==================== MOVE OUT (还盘) ====================

    public void handle(DiscReturnStartedCommand cmd) {
        ensureOneOf(TaskStep.BURN, TaskStep.MIGRATE);
        advanceTo(TaskStep.MOVE_OUT, TaskStatus.RUNNING);

        addEvent(DiscReturnStartedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(DiscReturnSucceededCommand cmd) {
        ensureStep(TaskStep.MOVE_OUT);
        completeCurrentStep();
        this.status = TaskStatus.COMPLETED;

        addEvent(DiscReturnSucceededEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType).build());
    }

    public void handle(DiscReturnFailedCommand cmd) {
        ensureStep(TaskStep.MOVE_OUT);
        markCurrentStepFailed(cmd.errorCode(), cmd.errorReason());

        addEvent(DiscReturnFailedEvent.builder()
                .taskId(taskId).discId(discId).driveId(driveId)
                .taskType(taskType)
                .errorCode(cmd.errorCode()).errorReason(errorReason).build());
    }

    // ==================== COMPOSITE (综合任务) ====================

    public void addDevice(DeviceId deviceId, List<DriveId> driveIds, List<DiscId> discIds) {
        if (this.taskType != TaskType.COMPOSITE) {
            throw new IllegalStateException("只有综合任务可以添加设备，当前类型：" + this.taskType);
        }
        validateNotTerminated();

        if (this.deviceId != null) {
            throw new IllegalStateException("设备已添加，当前设备ID：" + this.deviceId);
        }
        if (deviceId == null) throw new IllegalArgumentException("设备ID不能为空");
        if (driveIds == null || driveIds.isEmpty()) throw new IllegalArgumentException("光驱列表不能为空");
        if (discIds == null || discIds.isEmpty()) throw new IllegalArgumentException("光盘列表不能为空");

        this.deviceId = deviceId;
        this.driveIds = new ArrayList<>(driveIds);
        this.discIds = new ArrayList<>(discIds);
        this.step = TaskStep.DEVICE_CONFIG;

        addEvent(DeviceAddedEvent.builder()
                .taskId(this.taskId)
                .deviceId(deviceId)
                .driveIds(this.driveIds)
                .discIds(this.discIds)
                .build());
    }

    public boolean isFullyEquipped() {
        return this.deviceId != null &&
               this.driveIds != null && !this.driveIds.isEmpty() &&
               this.discIds != null && !this.discIds.isEmpty();
    }

    // ==================== STATE HELPERS ====================

    private void advanceTo(TaskStep nextStep, TaskStatus newStatus) {
        this.step = nextStep;
        this.stepStatus = StepStatus.RUNNING;
        this.status = newStatus;
    }

    private void completeCurrentStep() {
        this.stepStatus = StepStatus.SUCCESS;
    }

    private void markCurrentStepFailed(String errorCode, String errorReason) {
        this.stepStatus = StepStatus.FAILED;
        this.status = TaskStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }

    private void ensureStep(TaskStep expected) {
        if (this.step != expected) {
            throw new IllegalStateException(
                    "非法状态流转，当前 step=" + step + "，期望=" + expected);
        }
    }

    private void ensureOneOf(TaskStep... expected) {
        for (TaskStep s : expected) {
            if (this.step == s) return;
        }
        throw new IllegalStateException(
                "非法状态流转，当前 step=" + step + "，期望其中之一=" + java.util.Arrays.toString(expected));
    }

    private void validateNotTerminated() {
        if (this.status == TaskStatus.COMPLETED || this.status == TaskStatus.FAILED) {
            throw new IllegalStateException("任务已结束，无法修改，当前状态：" + this.status);
        }
    }
}
