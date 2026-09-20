package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DrivePosition;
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
    private List<DiscPosition> discPositions;
    private List<DrivePosition> drivePositions;

    public static Device register(DeviceId deviceId, String deviceName, String host, Integer port) {
        Device device = Device.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .status(DeviceStatus.ONLINE)
                .discPositions(new ArrayList<>())
                .drivePositions(new ArrayList<>())
                .build();
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .build());
        return device;
    }

    public static Device load(DeviceId deviceId, String deviceName, String host, Integer port,
                              DeviceStatus status, List<DiscPosition> discPositions, List<DrivePosition> drivePositions) {
        return Device.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .status(status)
                .discPositions(discPositions != null ? new ArrayList<>(discPositions) : new ArrayList<>())
                .drivePositions(drivePositions != null ? new ArrayList<>(drivePositions) : new ArrayList<>())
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

    public DiscPosition findDiscPosition(int column, int layer, int slot, int discIndex) {
        return DiscPosition.findByCoordinate(discPositions, column, layer, slot, discIndex).orElse(null);
    }

    public DrivePosition findDrivePosition(int driveIndex) {
        return DrivePosition.findByIndex(drivePositions, driveIndex).orElse(null);
    }
}
