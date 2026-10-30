package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.DriveId;

import java.util.Objects;

/**
 * 搬运目标（业务语义）：完整槽位、盘匣移动目标、光驱或归位。
 * <p>不含设备ID和硬件 Z 坐标；设备由调用方（Device 聚合）持有，Z 由设备型号标定在领域内解析。</p>
 */
public sealed interface CarryTarget
        permits CarryTarget.SlotTarget, CarryTarget.MagazineTarget,
        CarryTarget.DriveTarget, CarryTarget.HomeTarget {

    /** 完整光盘槽位目标。 */
    record SlotTarget(DiscPosition position) implements CarryTarget {
        public SlotTarget {
            Objects.requireNonNull(position, "槽位位置不能为空");
        }
    }

    /** 机械手移动到当前列上的指定盘匣。 */
    record MagazineTarget(MagazinePosition position) implements CarryTarget {
        public MagazineTarget {
            Objects.requireNonNull(position, "盘匣位置不能为空");
        }
    }

    /** 光驱目标。 */
    record DriveTarget(DriveId driveId) implements CarryTarget {
        public DriveTarget {
            Objects.requireNonNull(driveId, "光驱ID不能为空");
        }
    }

    /** 机械手归位目标。 */
    record HomeTarget() implements CarryTarget {
    }

    static CarryTarget toSlot(DiscPosition position) {
        return new SlotTarget(position);
    }

    static CarryTarget toMagazine(MagazinePosition position) {
        return new MagazineTarget(position);
    }

    static CarryTarget toDrive(DriveId driveId) {
        return new DriveTarget(driveId);
    }

    static CarryTarget home() {
        return new HomeTarget();
    }
}
