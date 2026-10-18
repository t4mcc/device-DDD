package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.magazine.SlotOccupiedEvent;
import org.dxy.domain.event.magazine.SlotReleasedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.MagazineOpenState;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 聚合根：盘匣（槽位唯一、开合状态）
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Magazine extends Aggregate {

    private MagazineId magazineId;
    private Integer column;
    private Integer layer;
    private Integer magazineNo;
    private MagazineOpenState openState;
    private Map<Integer, DiscId> slots;

    public static Magazine create(MagazineId magazineId, Integer column, Integer layer, Integer magazineNo) {
        return Magazine.builder()
                .magazineId(magazineId)
                .column(column)
                .layer(layer)
                .magazineNo(magazineNo)
                .openState(MagazineOpenState.CLOSED)
                .slots(new HashMap<>())
                .build();
    }

    public static Magazine load(MagazineId magazineId, Integer column, Integer layer, Integer magazineNo,
                                MagazineOpenState openState, Map<Integer, DiscId> slots) {
        return Magazine.builder()
                .magazineId(magazineId)
                .column(column)
                .layer(layer)
                .magazineNo(magazineNo)
                .openState(openState != null ? openState : MagazineOpenState.CLOSED)
                .slots(slots != null ? new HashMap<>(slots) : new HashMap<>())
                .build();
    }

    public void open(TaskId taskId) {
        if (openState == MagazineOpenState.OPEN) {
            return;
        }
        this.openState = MagazineOpenState.OPEN;
        addEvent(MagazineOpenedEvent.builder()
                .taskId(taskId)
                .magazineId(magazineId)
                .openedTime(LocalDateTime.now())
                .build());
    }

    public void close(TaskId taskId) {
        if (openState == MagazineOpenState.CLOSED) {
            return;
        }
        this.openState = MagazineOpenState.CLOSED;
        addEvent(MagazineClosedEvent.builder()
                .taskId(taskId)
                .magazineId(magazineId)
                .closedTime(LocalDateTime.now())
                .build());
    }

    public void occupySlot(TaskId taskId, Integer slotIndex, DiscId discId) {
        DiscId existing = slots.get(slotIndex);
        if (existing != null && !existing.equals(discId)) {
            throw new IllegalStateException("Slot already occupied: " + slotIndex);
        }
        slots.put(slotIndex, discId);
        addEvent(SlotOccupiedEvent.builder()
                .taskId(taskId)
                .magazineId(magazineId)
                .slotIndex(slotIndex)
                .discId(discId)
                .build());
    }

    public void releaseSlot(TaskId taskId, Integer slotIndex) {
        slots.remove(slotIndex);
        addEvent(SlotReleasedEvent.builder()
                .taskId(taskId)
                .magazineId(magazineId)
                .slotIndex(slotIndex)
                .build());
    }

    public boolean hasFreeSlot(Integer slotIndex) {
        return !slots.containsKey(slotIndex);
    }
}
