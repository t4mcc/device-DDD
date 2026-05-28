package org.dxy.infrastructure.device;

import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DefaultDeviceOperatorTest {

    @Test
    void getDeviceConfigReturnsStubResources() {
        DefaultDeviceOperator operator = new DefaultDeviceOperator();

        DeviceConfigSnapshot snapshot = operator.getDeviceConfig(DeviceConnection.builder()
                .deviceCode("DEV-1")
                .host("127.0.0.1")
                .port(9000)
                .build());

        assertEquals("DEV-1", snapshot.getDeviceCode());
        assertFalse(snapshot.getDrives().isEmpty());
        assertFalse(snapshot.getMagazines().isEmpty());
        assertFalse(snapshot.getSlots().isEmpty());
        assertFalse(snapshot.getRobots().isEmpty());
        assertNotNull(snapshot.getCollectedAt());
    }
}
