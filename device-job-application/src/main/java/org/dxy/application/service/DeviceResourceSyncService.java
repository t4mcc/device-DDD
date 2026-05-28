package org.dxy.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.DeviceConfigProvider;
import org.dxy.application.port.DeviceResourceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.constant.ResourceStatus;
import org.dxy.type.constant.ResourceType;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.dxy.type.dto.device.DeviceResourceSyncResult;
import org.dxy.type.dto.device.DriveConfig;
import org.dxy.type.dto.device.MagazineConfig;
import org.dxy.type.dto.device.RobotConfig;
import org.dxy.type.dto.device.SlotConfig;
import org.dxy.type.po.ResourcePO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceResourceSyncService {

    private final DeviceConfigProvider deviceConfigProvider;
    private final DeviceResourceRepository deviceResourceRepository;
    private final IdGenerator idGenerator;

    @Transactional
    public DeviceResourceSyncResult sync(DeviceResourceSyncRequest request) {
        SyncContext context = syncAndCollect(request);

        return DeviceResourceSyncResult.builder()
                .deviceCode(context.deviceCode)
                .driveCount(size(context.snapshot.getDrives()))
                .magazineCount(size(context.snapshot.getMagazines()))
                .slotCount(size(context.snapshot.getSlots()))
                .robotCount(size(context.snapshot.getRobots()))
                .createdCount(context.created)
                .updatedCount(context.updated)
                .statusCounts(context.statusCounts)
                .build();
    }

    @Transactional
    public SyncContext syncAndCollect(DeviceResourceSyncRequest request) {
        validate(request);

        DeviceConnection connection = DeviceConnection.builder()
                .deviceCode(request.getDeviceCode())
                .deviceName(request.getDeviceName())
                .host(request.getHost())
                .port(request.getPort())
                .build();
        DeviceConfigSnapshot snapshot = deviceConfigProvider.getDeviceConfig(connection);
        if (snapshot == null) {
            throw new IllegalStateException("Device config read failed: empty response");
        }

        String deviceCode = firstText(snapshot.getDeviceCode(), request.getDeviceCode(), request.getDeviceName());
        if (deviceCode == null) {
            throw new IllegalStateException("Device config read failed: missing device code");
        }

        Long deviceId = snapshot.getDeviceId();
        if (deviceId == null) {
            deviceId = idGenerator.generateId();
            snapshot.setDeviceId(deviceId);
        }
        if (snapshot.getDeviceName() == null || snapshot.getDeviceName().isBlank()) {
            snapshot.setDeviceName(request.getDeviceName());
        }

        SyncContext context = new SyncContext(snapshot, deviceId, deviceCode);
        syncDevice(snapshot, deviceCode, context);
        syncDrives(snapshot, deviceCode, context);
        syncMagazines(snapshot, deviceCode, context);
        syncSlots(snapshot, deviceCode, context);
        syncRobots(snapshot, deviceCode, context);
        return context;
    }

    private void syncDevice(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        ResourcePO resource = baseResource(snapshot, deviceCode, ResourceType.DEVICE, deviceCode, "IDLE");
        resource.setId(snapshot.getDeviceId());
        resource.setMetadataJson(metadataJson(null, "IDLE", null, null, snapshot.getDeviceName()));
        Long resourceId = upsert(resource, context);
        context.deviceResourceId = resourceId;
    }

    private void syncDrives(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (DriveConfig drive : safeList(snapshot.getDrives())) {
            ResourcePO resource = baseResource(snapshot, deviceCode, ResourceType.DRIVE, drive.getResourceCode(), drive.getStatus());
            resource.setMetadataJson(metadataJson(drive.getIndex(), drive.getStatus(), drive.getErrorCode(), drive.getErrorMessage(), null));
            Long resourceId = upsert(resource, context);
            context.driveIds.add(resourceId);
        }
    }

    private void syncMagazines(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (MagazineConfig magazine : safeList(snapshot.getMagazines())) {
            ResourcePO resource = baseResource(snapshot, deviceCode, ResourceType.MAGAZINE, magazine.getResourceCode(), magazine.getStatus());
            resource.setMetadataJson(metadataJson(magazine.getIndex(), magazine.getStatus(), magazine.getErrorCode(), magazine.getErrorMessage(), null));
            Long resourceId = upsert(resource, context);
            context.magazineIds.add(resourceId);
        }
    }

    private void syncSlots(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (SlotConfig slot : safeList(snapshot.getSlots())) {
            ResourcePO resource = baseResource(snapshot, deviceCode, ResourceType.SLOT, slot.getResourceCode(), slot.getStatus());
            resource.setMetadataJson(metadataJson(slot.getIndex(), slot.getStatus(), slot.getErrorCode(), slot.getErrorMessage(),
                    firstText(slot.getLoadedDiscCode(), slot.getMagazineCode())));
            Long resourceId = upsert(resource, context);
            context.slotIds.add(resourceId);
        }
    }

    private void syncRobots(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (RobotConfig robot : safeList(snapshot.getRobots())) {
            ResourcePO resource = baseResource(snapshot, deviceCode, ResourceType.ROBOT, robot.getResourceCode(), robot.getStatus());
            resource.setMetadataJson(metadataJson(robot.getIndex(), robot.getStatus(), robot.getErrorCode(), robot.getErrorMessage(), null));
            Long resourceId = upsert(resource, context);
            context.robotIds.add(resourceId);
        }
    }

    private ResourcePO baseResource(DeviceConfigSnapshot snapshot, String deviceCode, ResourceType type, String resourceCode, String status) {
        if (resourceCode == null || resourceCode.isBlank()) {
            throw new IllegalStateException("Device config read failed: missing " + type + " resource code");
        }
        return ResourcePO.builder()
                .id(idGenerator.generateId())
                .deviceId(snapshot.getDeviceId())
                .deviceCode(deviceCode)
                .resourceCode(resourceCode)
                .resourceType(type.name())
                .status(normalizeStatus(status).name())
                .build();
    }

    private Long upsert(ResourcePO resource, SyncContext context) {
        DeviceResourceRepository.UpsertResult result = deviceResourceRepository.upsertByDeviceTypeAndCode(resource);
        if (result.created()) {
            context.created++;
        } else {
            context.updated++;
        }
        context.statusCounts.merge(resource.getStatus(), 1L, Long::sum);
        return result.resourceId();
    }

    private ResourceStatus normalizeStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return ResourceStatus.IDLE;
        }
        String value = rawStatus.trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "IDLE", "AVAILABLE", "READY", "ONLINE", "EMPTY" -> ResourceStatus.IDLE;
            case "BUSY", "RUNNING", "WORKING" -> ResourceStatus.BUSY;
            case "OCCUPIED", "LOADED", "FULL" -> ResourceStatus.OCCUPIED;
            case "FAULT", "ERROR", "OFFLINE" -> ResourceStatus.FAULT;
            case "FAILED" -> ResourceStatus.FAILED;
            default -> ResourceStatus.FAULT;
        };
    }

    private String metadataJson(Integer index, String rawStatus, String errorCode, String errorMessage, String loadedDiscCode) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("index", index);
        metadata.put("rawStatus", rawStatus);
        metadata.put("errorCode", errorCode);
        metadata.put("errorMessage", errorMessage);
        metadata.put("loadedDiscCode", loadedDiscCode);
        StringBuilder json = new StringBuilder("{");
        metadata.entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .forEach(entry -> {
                    if (json.length() > 1) {
                        json.append(',');
                    }
                    json.append('"').append(escapeJson(entry.getKey())).append('"').append(':');
                    Object value = entry.getValue();
                    if (value instanceof Number) {
                        json.append(value);
                    } else {
                        json.append('"').append(escapeJson(String.valueOf(value))).append('"');
                    }
                });
        json.append('}');
        return json.toString();
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private void validate(DeviceResourceSyncRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Sync request must not be null");
        }
        if (request.getHost() == null || request.getHost().isBlank()) {
            throw new IllegalArgumentException("Device host must not be blank");
        }
        if (request.getPort() == null || request.getPort() <= 0) {
            throw new IllegalArgumentException("Device port must be positive");
        }
    }

    private String firstText(String... values) {
        return Stream.of(values)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .findFirst()
                .orElse(null);
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private int size(List<?> values) {
        return values == null ? 0 : values.size();
    }

    public static class SyncContext {
        private final DeviceConfigSnapshot snapshot;
        private final Long deviceId;
        private final String deviceCode;
        private Long deviceResourceId;
        private final java.util.List<Long> robotIds = new java.util.ArrayList<>();
        private final java.util.List<Long> driveIds = new java.util.ArrayList<>();
        private final java.util.List<Long> magazineIds = new java.util.ArrayList<>();
        private final java.util.List<Long> slotIds = new java.util.ArrayList<>();
        private int created;
        private int updated;
        private final Map<String, Long> statusCounts = new LinkedHashMap<>();

        private SyncContext(DeviceConfigSnapshot snapshot, Long deviceId, String deviceCode) {
            this.snapshot = snapshot;
            this.deviceId = deviceId;
            this.deviceCode = deviceCode;
        }

        public DeviceConfigSnapshot getSnapshot() {
            return snapshot;
        }

        public Long getDeviceId() {
            return deviceId;
        }

        public Long getDeviceResourceId() {
            return deviceResourceId;
        }

        public String getDeviceCode() {
            return deviceCode;
        }

        public java.util.List<Long> getRobotIds() {
            return robotIds;
        }

        public java.util.List<Long> getDriveIds() {
            return driveIds;
        }

        public java.util.List<Long> getMagazineIds() {
            return magazineIds;
        }

        public java.util.List<Long> getSlotIds() {
            return slotIds;
        }

        public DeviceResourceSyncResult toResult() {
            return DeviceResourceSyncResult.builder()
                    .deviceCode(deviceCode)
                    .driveCount(snapshot.getDrives() == null ? 0 : snapshot.getDrives().size())
                    .magazineCount(snapshot.getMagazines() == null ? 0 : snapshot.getMagazines().size())
                    .slotCount(snapshot.getSlots() == null ? 0 : snapshot.getSlots().size())
                    .robotCount(snapshot.getRobots() == null ? 0 : snapshot.getRobots().size())
                    .createdCount(created)
                    .updatedCount(updated)
                    .statusCounts(statusCounts)
                    .build();
        }
    }
}
