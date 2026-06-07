package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;

@Getter
public class Device extends Aggregate {
    private DeviceId deviceId;
    private String deviceName;
    private String host;
    private Integer port;

    public static Device register(TaskId taskId, DeviceId deviceId, String deviceName, String host, Integer port) {
        if (deviceId == null) throw new IllegalArgumentException("deviceId cannot be null");
        if (deviceName == null || deviceName.isBlank()) throw new IllegalArgumentException("deviceName cannot be blank");
        if (host == null || host.isBlank()) throw new IllegalArgumentException("host cannot be blank");
        if (port == null || port <= 0) throw new IllegalArgumentException("port must be positive");

        Device device = new Device();
        device.deviceId = deviceId;
        device.deviceName = deviceName;
        device.host = host;
        device.port = port;
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .taskId(taskId)
                .deviceName(deviceName)
                .host(host)
                .port(port)
                .build());
        return device;
    }

    public static Device load(DeviceId deviceId, String deviceName, String host, Integer port) {
        Device device = new Device();
        device.deviceId = deviceId;
        device.deviceName = deviceName;
        device.host = host;
        device.port = port;
        return device;
    }
}
