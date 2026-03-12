package org.dxy.domain.model.aggregate;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.type.constant.LocationType;

/**
 * @ description: 光盘聚合根
 * @ author: dxy
 * @ createTime: 2026/3/12 20:58
 */
@Getter
@AllArgsConstructor
public class DiscAggregate {

    /** 光盘唯一标识 */
    private DiscId discId;

    /** 光盘当前所在位置（盘匣或光驱） */
    private DiscLocation location;

    // ================== 状态判断 ==================

    /** 判断光盘是否在盘匣 */
    public boolean isInSlot() {
        return location.getType() == LocationType.SLOT;
    }

    /** 判断光盘是否在光驱 */
    public boolean isInDrive() {
        return location.getType() == LocationType.DRIVE;
    }

    // ================== 位置信息 ==================

    /** 获取光盘所在的盘匣格位 */
    public SlotId currentSlot() {
        if (!isInSlot()) {
            throw new IllegalStateException("光盘不在盘匣中，无法获取盘位");
        }
        return location.getSlotId();
    }

    /** 获取光盘所在的光驱 */
    public DriveId currentDrive() {
        if (!isInDrive()) {
            throw new IllegalStateException("光盘不在光驱中，无法获取光驱");
        }
        return location.getDriveId();
    }

    // ================== 领域行为 ==================

    /**
     * 将光盘从盘匣移动到光驱
     *
     * @param driveId 目标光驱
     */
    public void moveToDrive(DriveId driveId) {
        if (!isInSlot()) {
            throw new IllegalStateException("光盘必须在盘匣才能移动到光驱");
        }
        this.location = DiscLocation.inDrive(driveId);
    }

    /**
     * 将光盘从光驱归还到盘匣
     *
     * @param slotId 目标盘位
     */
    public void returnToSlot(SlotId slotId) {
        if (!isInDrive()) {
            throw new IllegalStateException("光盘不在光驱中，无法归还到盘匣");
        }
        this.location = DiscLocation.inSlot(slotId);
    }
}
