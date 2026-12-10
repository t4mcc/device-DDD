package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.MagazineId;

/**
 * 初始化盘匣槽位：校准槽位并确认是否有盘。
 *
 * @param magazineId 盘匣标识
 * @param slotIndex  槽位号，从 1 开始
 */
public record InitializeSlotSpec(MagazineId magazineId, int slotIndex) implements TaskSpec {

    public InitializeSlotSpec {
        if (magazineId == null || magazineId.value() == null) {
            throw new IllegalArgumentException("初始化槽位必须指定盘匣ID");
        }
        if (slotIndex < 1) {
            throw new IllegalArgumentException("初始化槽位号必须从 1 开始: " + slotIndex);
        }
    }

    @Override
    public TaskType type() {
        return TaskType.INITIALIZE_SLOT;
    }
}
