package org.dxy.application.saga;


import lombok.Data;
import lombok.Getter;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/2/22 21:56
 */
@Getter
public class BurnTaskSagaState {

    private Long sagaId;
    private Long discId;

    private boolean moved;
    private boolean burned;
    private boolean returned;

    private BurnTaskSagaState() {}

    public static BurnTaskSagaState init(Long sagaId, Long discId) {
        BurnTaskSagaState state = new BurnTaskSagaState();
        state.sagaId = sagaId;
        state.discId = discId;
        state.moved = false;
        state.burned = false;
        state.returned = false;
        return state;
    }

    public void markMoved() {
        if (moved) return; // 幂等
        this.moved = true;
    }

    public void markBurned() {
        if (!moved) {
            throw new IllegalStateException("Disc not moved yet");
        }
        this.burned = true;
    }

    public void markReturned() {
        if (!burned) {
            throw new IllegalStateException("Disc not burned yet");
        }
        this.returned = true;
    }

    public boolean isCompleted() {
        return moved && burned && returned;
    }
}