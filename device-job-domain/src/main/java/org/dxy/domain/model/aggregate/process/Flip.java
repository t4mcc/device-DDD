package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.FlipId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 翻盘流程聚合。
 */
@Getter
public class Flip extends Aggregate {

    private final FlipId flipId;
    private final TaskId taskId;
    private final DiscId discId;
    private final String side;
    private ProcessStatus status;

    private Flip(FlipId flipId, TaskId taskId, DiscId discId, String side) {
        if (flipId == null || flipId.value() == null) {
            throw new IllegalArgumentException("缈荤洏娴佺▼ID涓嶈兘涓虹┖");
        }
        if (taskId == null) {
            throw new IllegalArgumentException("浠诲姟ID涓嶈兘涓虹┖");
        }
        this.flipId = flipId;
        this.taskId = taskId;
        this.discId = discId;
        this.side = side;
        this.status = ProcessStatus.RUNNING;
    }

    public static Flip create(FlipId flipId, TaskId taskId, DiscId discId, String side) {
        return new Flip(flipId, taskId, discId, side);
    }

    public static Flip load(FlipId flipId, TaskId taskId, DiscId discId, String side, ProcessStatus status) {
        Flip flip = new Flip(flipId, taskId, discId, side);
        flip.applyStatus(status);
        return flip;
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
        return ProcessType.FLIP;
    }
}
