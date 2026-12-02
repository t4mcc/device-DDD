package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 移盘流程聚合。
 */
@Getter
public class Move extends ProcessRecord {

    private final DiscId discId;
    private final DeviceId deviceId;
    private final String sourceLocation;
    private final String targetLocation;
    private final int attemptCount;

    private Move(Long processId, TaskId taskId, DiscId discId, DeviceId deviceId,
                 String sourceLocation, String targetLocation, int attemptCount) {
        super(processId, taskId);
        this.discId = discId;
        this.deviceId = deviceId;
        this.sourceLocation = sourceLocation;
        this.targetLocation = targetLocation;
        this.attemptCount = attemptCount;
    }

    public static Move create(Long processId, TaskId taskId, DiscId discId, DeviceId deviceId,
                              String sourceLocation, String targetLocation) {
        return new Move(processId, taskId, discId, deviceId, sourceLocation, targetLocation, 0);
    }

    public static Move load(Long processId, TaskId taskId, DiscId discId, DeviceId deviceId,
                            String sourceLocation, String targetLocation, int attemptCount,
                            ProcessStatus status) {
        Move move = new Move(processId, taskId, discId, deviceId, sourceLocation, targetLocation, attemptCount);
        if (status != null) {
            switch (status) {
                case COMPLETED -> move.complete();
                case FAILED -> move.fail();
                case CANCELLED -> move.cancel();
                case UNKNOWN -> move.markUnknown();
                case MANUAL_REQUIRED -> move.requireManual();
                default -> {
                }
            }
        }
        return move;
    }

    @Override
    public ProcessType getProcessType() {
        return ProcessType.MOVE;
    }
}
