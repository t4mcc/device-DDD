package org.dxy.infrastructure.device;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DefaultDeviceOperatorTest {

    private final DefaultDeviceOperator operator = new DefaultDeviceOperator();

    @Test
    void allHardwareActionsReturnOk() {
        DeviceId deviceId = DeviceId.builder().value(1L).build();
        RobotId robotId = RobotId.builder().value(1L).build();
        DiscId discId = DiscId.builder().value(10L).build();
        DriveId driveId = DriveId.builder().value(20L).build();
        DiscPosition position = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();

        assertTrue(operator.rotateDrum(deviceId, 1).isSuccess());
        assertTrue(operator.pickDisc(robotId, discId, position).isSuccess());
        assertTrue(operator.carryMove(robotId, 100).isSuccess());
        assertTrue(operator.placeDisc(robotId, discId, LocationType.DRIVE, 20L).isSuccess());
        assertTrue(operator.ejectTray(driveId).isSuccess());
        assertTrue(operator.retractTray(driveId).isSuccess());
        assertTrue(operator.startBurn(driveId).isSuccess());
        assertTrue(operator.startScan(driveId).isSuccess());
        assertTrue(operator.startMigrate(driveId).isSuccess());
    }
}
