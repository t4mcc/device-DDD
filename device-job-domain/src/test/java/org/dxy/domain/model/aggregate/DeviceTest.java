package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.DeviceStatus;
import org.dxy.domain.model.vo.DrumStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeviceTest {

    private final Device device = Device.create(
            DeviceId.builder().value(1L).build(), "127.0.0.1", 9000, DeviceModel.CDL_600_12);

    @Test
    void 机械手目标必须在转筒几何范围内() {
        CarryTarget target = device.resolveRobotArmTarget(12, 5);

        CarryTarget.MagazineTarget magazine = assertInstanceOf(CarryTarget.MagazineTarget.class, target);
        assertEquals(1, magazine.position().column());
        assertEquals(12, magazine.position().layer());
        assertEquals(5, magazine.position().magazineSlot());

        assertThrows(IllegalArgumentException.class, () -> device.resolveRobotArmTarget(13, 5));
        assertThrows(IllegalArgumentException.class, () -> device.resolveRobotArmTarget(12, 6));
        assertThrows(IllegalArgumentException.class, () -> device.resolveRobotArmTarget(0, 1));
        assertThrows(IllegalArgumentException.class, () -> device.resolveRobotArmTarget(1, 0));
        assertThrows(IllegalArgumentException.class, () -> device.resolveRobotArmTarget(null, 1));
    }

    @Test
    void 解析目标使用转筒当前列() {
        Device loaded = loadWithDrum(Drum.restore(6, 12, 5, 12, DrumStatus.LOCKED, 2));

        CarryTarget.MagazineTarget target = assertInstanceOf(
                CarryTarget.MagazineTarget.class, loaded.resolveRobotArmTarget(1, 1));
        assertEquals(2, target.position().column());
    }

    @Test
    void 转筒未锁定或当前列无效时拒绝解析() {
        Device rotating = loadWithDrum(Drum.restore(6, 12, 5, 12, DrumStatus.ROTATING, 0));
        assertThrows(IllegalStateException.class, () -> rotating.resolveRobotArmTarget(1, 1));

        Device invalidColumn = loadWithDrum(Drum.restore(6, 12, 5, 12, DrumStatus.LOCKED, 99));
        assertThrows(IllegalStateException.class, () -> invalidColumn.resolveRobotArmTarget(1, 1));
    }

    private Device loadWithDrum(Drum drum) {
        return Device.load(DeviceId.builder().value(1L).build(), "127.0.0.1", 9000,
                DeviceModel.CDL_600_12, DeviceStatus.ONLINE, true, drum, RobotArm.create());
    }
}
