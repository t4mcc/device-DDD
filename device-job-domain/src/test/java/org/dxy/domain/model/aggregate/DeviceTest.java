package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeviceTest {

    private final Device device = Device.create(
            DeviceId.builder().value(1L).build(), "127.0.0.1", 9000, DeviceModel.CDL_600_12);

    @Test
    void 机械手目标必须在转筒几何范围内() {
        assertDoesNotThrow(() -> device.validateRobotTarget(12, 5));

        assertThrows(IllegalArgumentException.class, () -> device.validateRobotTarget(13, 5));
        assertThrows(IllegalArgumentException.class, () -> device.validateRobotTarget(12, 6));
        assertThrows(IllegalArgumentException.class, () -> device.validateRobotTarget(0, 1));
        assertThrows(IllegalArgumentException.class, () -> device.validateRobotTarget(1, 0));
        assertThrows(IllegalArgumentException.class, () -> device.validateRobotTarget(null, 1));
    }
}
