package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;

/**
 * 光盘位置（类型化）：表达“容器 + 槽内位置”，替代“坐标 + 多个可空字段”。
 * <p>盘匣的物理坐标（列/层/盘匣号）属于 {@code Magazine}，不在这里冗余。</p>
 */
public sealed interface DiscLocation {

    /** 在盘匣槽位 */
    record InMagazineSlot(MagazineId magazineId, int slotIndex) implements DiscLocation {
    }

    /** 在光驱 */
    record InDrive(DriveId driveId) implements DiscLocation {
    }

    /** 机械手携带中 */
    record Carried() implements DiscLocation {
    }

    /** 未知/异常（掉盘、离线、损坏等，无有效位置） */
    record Unknown() implements DiscLocation {
    }
}
