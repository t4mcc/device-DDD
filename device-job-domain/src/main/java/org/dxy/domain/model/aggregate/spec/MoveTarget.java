package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;

/**
 * 移盘目标：光盘可以被移动到的物理位置。
 * <p>只允许盘匣槽位或光驱；机械手携带中、未知位置不能作为目标。</p>
 */
public sealed interface MoveTarget permits MoveTarget.ToSlot, MoveTarget.ToDrive {

    /**
     * 目标盘匣槽位。
     *
     * @param magazineId 目标盘匣
     * @param slotIndex  目标槽位，从 1 开始
     */
    record ToSlot(MagazineId magazineId, int slotIndex) implements MoveTarget {

        public ToSlot {
            if (magazineId == null || magazineId.value() == null) {
                throw new IllegalArgumentException("移盘目标盘匣不能为空");
            }
            if (slotIndex < 1) {
                throw new IllegalArgumentException("移盘目标槽位必须从 1 开始: " + slotIndex);
            }
        }
    }

    /**
     * 目标光驱。
     *
     * @param driveId 目标光驱
     */
    record ToDrive(DriveId driveId) implements MoveTarget {

        public ToDrive {
            if (driveId == null || driveId.value() == null) {
                throw new IllegalArgumentException("移盘目标光驱不能为空");
            }
        }
    }
}
