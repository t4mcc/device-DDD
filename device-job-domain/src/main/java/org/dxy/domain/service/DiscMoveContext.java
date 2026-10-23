package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 移盘上下文：应用层加载聚合并按方向构造，非法组合不可表达。
 */
public sealed interface DiscMoveContext
        permits DiscMoveContext.SlotToDrive, DiscMoveContext.SlotToSlot, DiscMoveContext.DriveToSlot {

    TaskId taskId();

    Disc disc();

    Device device();

    /** 槽位 → 光驱 */
    record SlotToDrive(TaskId taskId, Disc disc, Device device,
                       Magazine sourceMagazine, DiscLocation.InMagazineSlot from,
                       Drive targetDrive, DiscLocation.InDrive to) implements DiscMoveContext {
    }

    /** 槽位 → 槽位 */
    record SlotToSlot(TaskId taskId, Disc disc, Device device,
                      Magazine sourceMagazine, DiscLocation.InMagazineSlot from,
                      Magazine targetMagazine, DiscLocation.InMagazineSlot to) implements DiscMoveContext {
    }

    /** 光驱 → 槽位 */
    record DriveToSlot(TaskId taskId, Disc disc, Device device,
                       Drive sourceDrive, DiscLocation.InDrive from,
                       Magazine targetMagazine, DiscLocation.InMagazineSlot to) implements DiscMoveContext {
    }
}
