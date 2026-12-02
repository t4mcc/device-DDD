package org.dxy.domain.model.aggregate.process;

import lombok.Getter;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 翻盘流程聚合。
 */
@Getter
public class Flip extends ProcessRecord {

    private final DiscId discId;
    private final String side;

    private Flip(Long processId, TaskId taskId, DiscId discId, String side) {
        super(processId, taskId);
        this.discId = discId;
        this.side = side;
    }

    public static Flip create(Long processId, TaskId taskId, DiscId discId, String side) {
        return new Flip(processId, taskId, discId, side);
    }

    public static Flip load(Long processId, TaskId taskId, DiscId discId, String side, ProcessStatus status) {
        Flip flip = new Flip(processId, taskId, discId, side);
        if (status != null) {
            switch (status) {
                case COMPLETED -> flip.complete();
                case FAILED -> flip.fail();
                case CANCELLED -> flip.cancel();
                case UNKNOWN -> flip.markUnknown();
                case MANUAL_REQUIRED -> flip.requireManual();
                default -> {
                }
            }
        }
        return flip;
    }

    @Override
    public ProcessType getProcessType() {
        return ProcessType.FLIP;
    }
}
