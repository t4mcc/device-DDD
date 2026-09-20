package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.type.constant.DeviceStatus;

import java.util.ArrayList;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Device extends Aggregate {

    private DeviceId deviceId;
    private String deviceName;
    private String host;
    private Integer port;
    private DeviceStatus status;
    private List<DriveSlot> driveSlots;

    @Getter
    @Builder
    @AllArgsConstructor(access = AccessLevel.PRIVATE)
    public static class DriveSlot {
        private Long driveId;
        private String driveCode;
        private int index;
    }

    public static Device register(DeviceId deviceId, String deviceName, String host, Integer port) {
        Device device = Device.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .status(DeviceStatus.ONLINE)
                .driveSlots(new ArrayList<>())
                .build();
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .build());
        return device;
    }

    public static Device load(DeviceId deviceId, String deviceName, String host, Integer port, DeviceStatus status) {
        return Device.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .status(status)
                .driveSlots(new ArrayList<>())
                .build();
    }

    public void changeStatus(DeviceStatus newStatus) {
        DeviceStatus oldStatus = this.status;
        this.status = newStatus;
        addEvent(DeviceStatusChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build());
    }
}
