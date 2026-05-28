package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.SlotId;

import java.util.ArrayList;
import java.util.List;

@Getter
public class Device extends Aggregate {
    private DeviceId deviceId;
    private String deviceName;
    private String host;
    private Integer port;
    private List<RobotId> robotIds;
    private List<DriveId> driveIds;
    private List<SlotId> slotIds;

    public static Device register(DeviceId deviceId,
                                  String deviceName,
                                  String host,
                                  Integer port,
                                  List<RobotId> robotIds,
                                  List<DriveId> driveIds,
                                  List<SlotId> slotIds) {
        if (deviceId == null) {
            throw new IllegalArgumentException("deviceId cannot be null");
        }
        if (deviceName == null || deviceName.isBlank()) {
            throw new IllegalArgumentException("deviceName cannot be blank");
        }
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("host cannot be blank");
        }
        if (port == null || port <= 0) {
            throw new IllegalArgumentException("port must be positive");
        }
        if (robotIds == null || robotIds.isEmpty()) {
            throw new IllegalArgumentException("device must have one robot");
        }
        if (driveIds == null || driveIds.isEmpty()) {
            throw new IllegalArgumentException("device must have drives");
        }
        if (slotIds == null || slotIds.isEmpty()) {
            throw new IllegalArgumentException("device must have slots");
        }

        Device device = new Device();
        device.deviceId = deviceId;
        device.deviceName = deviceName;
        device.host = host;
        device.port = port;
        device.robotIds = new ArrayList<>(robotIds);
        device.driveIds = new ArrayList<>(driveIds);
        device.slotIds = new ArrayList<>(slotIds);
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .robotIds(device.robotIds)
                .driveIds(device.driveIds)
                .slotIds(device.slotIds)
                .build());
        return device;
    }
}
