package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.magazine.SlotOccupiedEvent;
import org.dxy.domain.event.magazine.SlotReleasedEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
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

    /** 盘匣ID */
    private MagazineId magazineId;
    /** 所属设备 */
    private DeviceId deviceId;
    /** 所在列（转筒圆周均分，列号 0 基） */
    private Integer column;
    /** 所在层 */
    private Integer layer;
    /** 层内盘匣号 */
    private Integer magazineNo;
    /** 开合状态：关闭/拉开 */
    private MagazineOpenState openState;
    /** 槽位占用：槽位序号 → 光盘ID（规则6：槽位唯一） */
    private Map<Integer, DiscId> slots;

    public static Magazine create(DeviceId deviceId, MagazineId magazineId,
                                  Integer column, Integer layer, Integer magazineNo) {
        return Magazine.builder()
                .magazineId(magazineId)
                .deviceId(deviceId)
                .column(column)
                .layer(layer)
                .magazineNo(magazineNo)
                .openState(MagazineOpenState.CLOSED)
                .slots(new HashMap<>())
                .build();
    }

    public static Magazine load(DeviceId deviceId, MagazineId magazineId,
                                Integer column, Integer layer, Integer magazineNo,
                                MagazineOpenState openState, Map<Integer, DiscId> slots) {
        return Magazine.builder()
                .magazineId(magazineId)
                .deviceId(deviceId)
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

    /** 该盘匣内第 {@code slotIndex} 槽位的物理坐标（列/层/盘匣号来自盘匣本身）。 */
    public DiscPosition toPosition(int slotIndex) {
        return DiscPosition.builder()
                .column(column)
                .layer(layer)
                .slot(magazineNo)
                .discIndex(slotIndex)
                .build();
    }
}
