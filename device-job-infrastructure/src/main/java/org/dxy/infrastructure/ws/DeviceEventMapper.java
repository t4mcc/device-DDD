package org.dxy.infrastructure.ws;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscLocationUpdatedEvent;
import org.dxy.domain.event.drive.DriveStatusChangedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.DiscReturnedEvent;
import org.dxy.domain.event.robot.RobotArmMovedEvent;
import org.dxy.domain.event.robot.RobotStateChangedEvent;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.infrastructure.device.AxisResolver;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 领域事件 → WebSocket 事件报文映射。
 * <p>只映射设备运动相关事件；未映射的事件返回 null（不下发）。
 * payload 只放基础类型与字符串，不放时间对象（时间统一用报文 ts）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceEventMapper {

    private final MagazineRepository magazineRepository;

    public static final String DRUM_ROTATED = "DRUM_ROTATED";
    public static final String ROBOT_STATE_CHANGED = "ROBOT_STATE_CHANGED";
    public static final String ROBOT_ARM_MOVED = "ROBOT_ARM_MOVED";
    public static final String DISC_PICKED = "DISC_PICKED";
    public static final String DISC_PLACED = "DISC_PLACED";
    public static final String DISC_MOVED = "DISC_MOVED";
    public static final String DISC_RETURNED = "DISC_RETURNED";
    public static final String DISC_LOCATION_UPDATED = "DISC_LOCATION_UPDATED";
    public static final String TRAY_EJECTED = "TRAY_EJECTED";
    public static final String TRAY_RETRACTED = "TRAY_RETRACTED";
    public static final String DRIVE_STATUS_CHANGED = "DRIVE_STATUS_CHANGED";
    public static final String MAGAZINE_OPENED = "MAGAZINE_OPENED";
    public static final String MAGAZINE_CLOSED = "MAGAZINE_CLOSED";
    public static final String DEVICE_STATUS_CHANGED = "DEVICE_STATUS_CHANGED";
    public static final String BURN_STARTED = "BURN_STARTED";
    public static final String BURN_COMPLETED = "BURN_COMPLETED";
    public static final String BURN_FAILED = "BURN_FAILED";

    /**
     * 映射事件；未覆盖的事件返回 null。
     */
    public MappedDeviceEvent map(DomainEvent event) {
        MappedDeviceEvent mapped = mapEvent(event);
        if (mapped == null) {
            log.debug("[WS事件映射] 跳过未映射事件 | event={}",
                    event != null ? event.getClass().getSimpleName() : "null");
        } else {
            log.debug("[WS事件映射] 映射完成 | event={}, type={}, deviceId={}, discId={}, driveId={}, payload={}",
                    event.getClass().getSimpleName(), mapped.event(),
                    mapped.deviceId(), mapped.discId(), mapped.driveId(), mapped.payload());
        }
        return mapped;
    }

    /**
     * 纯映射逻辑：领域事件 → 出线报文，未覆盖的事件返回 null；日志由 {@link #map(DomainEvent)} 统一输出。
     */
    private MappedDeviceEvent mapEvent(DomainEvent event) {
        if (event instanceof DrumRotatedEvent e) {
            return new MappedDeviceEvent(DRUM_ROTATED, e.deviceId().value(), null, null, payload(
                    "taskId", id(e.taskId()),
                    "fromColumn", e.fromColumn(),
                    "toColumn", e.toColumn()));
        }
        if (event instanceof RobotStateChangedEvent e) {
            return new MappedDeviceEvent(ROBOT_STATE_CHANGED, null, null, null, payload(
                    "deviceId", e.deviceId().value(),
                    "oldStatus", name(e.oldStatus()),
                    "newStatus", name(e.newStatus())));
        }
        if (event instanceof RobotArmMovedEvent e) {
            return new MappedDeviceEvent(ROBOT_ARM_MOVED, e.deviceId().value(), null, null, payload(
                    "deviceId", e.deviceId().value(),
                    "zPosition", AxisResolver.zFor(e.target())));
        }
        if (event instanceof DiscPickedEvent e) {
            return new MappedDeviceEvent(DISC_PICKED, null, e.discId().value(), null, payload(
                    "taskId", id(e.taskId()),
                    "deviceId", e.deviceId().value(),
                    "discId", e.discId().value(),
                    "sourceLocation", e.sourceLocation() != null ? formatPosition(e.sourceLocation()) : null));
        }
        if (event instanceof DiscPlacedEvent e) {
            return new MappedDeviceEvent(DISC_PLACED, null, e.discId().value(), null, payload(
                    "taskId", id(e.taskId()),
                    "deviceId", e.deviceId().value(),
                    "discId", e.discId().value(),
                    "targetType", name(e.targetType()),
                    "targetRef", e.targetRef()));
        }
        if (event instanceof DiscMovedEvent e) {
            CarryTarget target = e.target();
            Long targetDriveId = target instanceof CarryTarget.DriveTarget drive
                    ? drive.driveId().value() : null;
            DiscPosition targetPosition = target instanceof CarryTarget.SlotTarget slot
                    ? slot.position() : null;
            return new MappedDeviceEvent(DISC_MOVED, e.deviceId().value(), e.discId().value(), targetDriveId, payload(
                    "taskId", id(e.taskId()),
                    "discId", e.discId().value(),
                    "targetType", targetType(target),
                    "targetDriveId", targetDriveId,
                    "targetColumn", targetPosition != null ? targetPosition.column() : null,
                    "targetLayer", targetPosition != null ? targetPosition.layer() : null,
                    "targetMagazineSlot", targetPosition != null ? targetPosition.magazineSlot() : null,
                    "targetDiscSlot", targetPosition != null ? targetPosition.discSlot() : null,
                    "targetZ", AxisResolver.zFor(target)));
        }
        if (event instanceof DiscReturnedEvent e) {
            return new MappedDeviceEvent(DISC_RETURNED, e.deviceId().value(), e.discId().value(), null, payload(
                    "taskId", id(e.taskId()),
                    "discId", e.discId().value(),
                    "sourceDriveId", e.sourceDriveId() != null ? e.sourceDriveId().value() : null,
                    "homeLocation", e.homeLocation() != null ? formatPosition(e.homeLocation()) : null));
        }
        if (event instanceof DiscLocationUpdatedEvent e) {
            Long driveId = e.location() instanceof DiscLocation.InDrive drive ? drive.driveId().value() : null;
            return new MappedDeviceEvent(DISC_LOCATION_UPDATED, null, e.discId().value(), null, payload(
                    "discId", e.discId().value(),
                    "location", locationKey(e.location()),
                    "currentDriveId", driveId));
        }
        if (event instanceof TrayEjectedEvent e) {
            return new MappedDeviceEvent(TRAY_EJECTED, null, null, e.driveId().value(), payload(
                    "taskId", id(e.taskId()),
                    "driveId", e.driveId().value()));
        }
        if (event instanceof TrayRetractedEvent e) {
            return new MappedDeviceEvent(TRAY_RETRACTED, null, null, e.driveId().value(), payload(
                    "taskId", id(e.taskId()),
                    "driveId", e.driveId().value()));
        }
        if (event instanceof DriveStatusChangedEvent e) {
            return new MappedDeviceEvent(DRIVE_STATUS_CHANGED, e.deviceId().value(), null, e.driveId().value(), payload(
                    "driveId", e.driveId().value(),
                    "oldStatus", name(e.oldStatus()),
                    "newStatus", name(e.newStatus())));
        }
        if (event instanceof MagazineOpenedEvent e) {
            return new MappedDeviceEvent(MAGAZINE_OPENED, null, null, null, payload(
                    "taskId", id(e.taskId()),
                    "magazineId", e.magazineId().value()));
        }
        if (event instanceof MagazineClosedEvent e) {
            return new MappedDeviceEvent(MAGAZINE_CLOSED, null, null, null, payload(
                    "taskId", id(e.taskId()),
                    "magazineId", e.magazineId().value()));
        }
        if (event instanceof DeviceStatusChangedEvent e) {
            return new MappedDeviceEvent(DEVICE_STATUS_CHANGED, e.deviceId().value(), null, null, payload(
                    "oldStatus", name(e.oldStatus()),
                    "newStatus", name(e.newStatus())));
        }
        if (event instanceof BurnStartedEvent e) {
            Long discId = e.discId() != null ? e.discId().value() : null;
            Long driveId = e.driveId() != null ? e.driveId().value() : null;
            return new MappedDeviceEvent(BURN_STARTED, e.deviceId().value(), discId, driveId, payload(
                    "taskId", id(e.taskId()),
                    "discId", discId,
                    "driveId", driveId));
        }
        if (event instanceof BurnCompletedEvent e) {
            Long discId = e.discId() != null ? e.discId().value() : null;
            Long driveId = e.driveId() != null ? e.driveId().value() : null;
            return new MappedDeviceEvent(BURN_COMPLETED, e.deviceId().value(), discId, driveId, payload(
                    "taskId", id(e.taskId()),
                    "discId", discId,
                    "driveId", driveId,
                    "result", e.result()));
        }
        if (event instanceof BurnFailedEvent e) {
            Long discId = e.discId() != null ? e.discId().value() : null;
            Long driveId = e.driveId() != null ? e.driveId().value() : null;
            return new MappedDeviceEvent(BURN_FAILED, e.deviceId().value(), discId, driveId, payload(
                    "taskId", id(e.taskId()),
                    "discId", discId,
                    "driveId", driveId,
                    "errorCode", e.errorCode(),
                    "errorReason", e.reason()));
        }
        return null;
    }

    /**
     * 可变参数构造 payload（键值成对），值为 null 的键跳过。
     * <p>示例：{@code payload("taskId", 1001, "toColumn", 3)}
     * → {@code {"taskId":1001,"toColumn":3}}。</p>
     */
    private Map<String, Object> payload(Object... kv) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object value = kv[i + 1];
            if (value != null) {
                map.put(String.valueOf(kv[i]), value);
            }
        }
        return map;
    }

    private Long id(TaskId taskId) {
        return taskId != null ? taskId.value() : null;
    }

    /** 类型化位置 → 台账位置字符串（盘匣坐标由盘匣解析）。 */
    private String locationKey(DiscLocation location) {
        if (location instanceof DiscLocation.InMagazineSlot slot) {
            var magazine = magazineRepository.getById(slot.magazineId());
            return magazine != null ? formatPosition(magazine.toPosition(slot.discSlot())) : null;
        }
        if (location instanceof DiscLocation.InDrive drive) {
            return "DRIVE:" + drive.driveId().value();
        }
        return null;
    }

    private String formatPosition(DiscPosition position) {
        return position.column() + "-" + position.layer() + "-"
                + position.magazineSlot() + "-" + position.discSlot();
    }

    private String targetType(CarryTarget target) {
        if (target instanceof CarryTarget.DriveTarget) {
            return "DRIVE";
        }
        if (target instanceof CarryTarget.SlotTarget) {
            return "SLOT";
        }
        if (target instanceof CarryTarget.MagazineTarget) {
            return "MAGAZINE";
        }
        return "HOME";
    }
    private String name(Enum<?> value) {
        return value != null ? value.name() : null;
    }
}
