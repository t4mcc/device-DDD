package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.ArrayList;
import java.util.List;

@Getter
public class Device extends Aggregate {
    private DeviceId deviceId;
    private TaskId taskId;
    private String deviceName;
    private String host;
    private Integer port;
    private List<RobotId> robotIds = new ArrayList<>();
    private List<DriveId> driveIds = new ArrayList<>();
    private List<MagazineId> magazineIds = new ArrayList<>();
    private List<DiscId> discIds = new ArrayList<>();

    public static Device register(TaskId taskId, DeviceId deviceId, String deviceName, String host, Integer port) {
        if (taskId == null) throw new IllegalArgumentException("taskId cannot be null");
        if (deviceId == null) throw new IllegalArgumentException("deviceId cannot be null");
        if (deviceName == null || deviceName.isBlank()) throw new IllegalArgumentException("deviceName cannot be blank");
        if (host == null || host.isBlank()) throw new IllegalArgumentException("host cannot be blank");
        if (port == null || port <= 0) throw new IllegalArgumentException("port must be positive");

        Device device = new Device();
        device.taskId = taskId;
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

    public void syncResources(List<RobotId> robots, List<DriveId> drives, List<MagazineId> magazines, List<DiscId> discs) {
        this.robotIds = new ArrayList<>(robots);
        this.driveIds = new ArrayList<>(drives);
        this.magazineIds = new ArrayList<>(magazines);
        this.discIds = discs == null ? new ArrayList<>() : new ArrayList<>(discs);
    }
}
