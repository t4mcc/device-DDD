package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.LocationType;
import org.dxy.domain.model.vo.DeviceResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DefaultDeviceOperatorTest {

    private final DefaultDeviceOperator operator = new DefaultDeviceOperator();

    @Test
    void allHardwareActionsReturnOk() {
        DeviceId deviceId = DeviceId.builder().value(1L).build();
        DiscId discId = DiscId.builder().value(10L).build();
        DriveId driveId = DriveId.builder().value(20L).build();
        DiscPosition position = new DiscPosition(1, 1, 1, 1);

        assertTrue(operator.rotateDrum(deviceId, 1).isSuccess());
        assertTrue(operator.pickDisc(deviceId, discId, position).isSuccess());
        assertTrue(operator.carryMove(deviceId, 100).isSuccess());
        assertTrue(operator.placeDisc(deviceId, discId, LocationType.DRIVE, 20L).isSuccess());
        assertTrue(operator.ejectTray(driveId).isSuccess());
        assertTrue(operator.retractTray(driveId).isSuccess());
        assertTrue(operator.startBurn(driveId).isSuccess());
        assertTrue(operator.startScan(driveId).isSuccess());
        assertTrue(operator.startMigrate(driveId).isSuccess());
    }
}
