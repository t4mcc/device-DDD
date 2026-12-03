package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MoveId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 移盘流程聚合。
 */
@Getter
public class Move extends Aggregate {

    private final MoveId moveId;
    private final TaskId taskId;
    private final DiscId discId;
    private final DeviceId deviceId;
    private final String sourceLocation;
    private final String targetLocation;
    private final int attemptCount;
    private ProcessStatus status;

    private Move(MoveId moveId, TaskId taskId, DiscId discId, DeviceId deviceId,
                 String sourceLocation, String targetLocation, int attemptCount) {
        if (moveId == null || moveId.value() == null) {
            throw new IllegalArgumentException("绉荤洏娴佺▼ID涓嶈兘涓虹┖");
        }
        if (taskId == null) {
            throw new IllegalArgumentException("浠诲姟ID涓嶈兘涓虹┖");
        }
        this.moveId = moveId;
        this.taskId = taskId;
        this.discId = discId;
        this.deviceId = deviceId;
        this.sourceLocation = sourceLocation;
        this.targetLocation = targetLocation;
        this.attemptCount = attemptCount;
        this.status = ProcessStatus.RUNNING;
    }

    public static Move create(MoveId moveId, TaskId taskId, DiscId discId, DeviceId deviceId,
                              String sourceLocation, String targetLocation) {
        return new Move(moveId, taskId, discId, deviceId, sourceLocation, targetLocation, 0);
    }

    public static Move load(MoveId moveId, TaskId taskId, DiscId discId, DeviceId deviceId,
                            String sourceLocation, String targetLocation, int attemptCount,
                            ProcessStatus status) {
        Move move = new Move(moveId, taskId, discId, deviceId, sourceLocation, targetLocation, attemptCount);
        move.applyStatus(status);
        return move;
    }

    public void complete() {
        status = ProcessStatus.COMPLETED;
    }

    public void fail() {
        status = ProcessStatus.FAILED;
    }

    public void cancel() {
        status = ProcessStatus.CANCELLED;
    }

    public void markUnknown() {
        status = ProcessStatus.UNKNOWN;
    }

    public void requireManual() {
        status = ProcessStatus.MANUAL_REQUIRED;
    }

    private void applyStatus(ProcessStatus value) {
        if (value == null) {
            return;
        }
        switch (value) {
            case COMPLETED -> complete();
            case FAILED -> fail();
            case CANCELLED -> cancel();
            case UNKNOWN -> markUnknown();
            case MANUAL_REQUIRED -> requireManual();
            default -> {
            }
        }
    }

    public ProcessType getProcessType() {
        return ProcessType.MOVE;
    }
}
