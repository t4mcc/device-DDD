package org.dxy.application.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.out.DeviceConfigProvider;
import org.dxy.application.port.out.DeviceResourceRepository;
import org.dxy.application.port.in.command.SyncDeviceResourceUseCase;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.constant.ResourceStatus;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.dxy.type.dto.device.DeviceResourceSyncResult;
import org.dxy.type.dto.device.DriveConfig;
import org.dxy.type.dto.device.MagazineConfig;
import org.dxy.type.dto.device.RobotConfig;
import org.dxy.type.dto.device.SlotConfig;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.RobotPO;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@Component
@RequiredArgsConstructor
public class SyncDeviceResourceUseCaseImpl implements SyncDeviceResourceUseCase {

    private final DeviceConfigProvider deviceConfigProvider;
    private final DeviceResourceRepository deviceResourceRepository;
    private final IdGenerator idGenerator;

    @Transactional
    @Override
    public DeviceResourceSyncResult execute(DeviceResourceSyncRequest request) {
        SyncContext context = syncAndCollect(request);
        return DeviceResourceSyncResult.builder()
                .deviceCode(context.deviceCode)
                .driveCount(size(context.snapshot.getDrives()))
                .magazineCount(size(context.snapshot.getMagazines()))
                .slotCount(size(context.snapshot.getSlots()))
                .robotCount(size(context.snapshot.getRobots()))
                .discCount(context.discIds.size())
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
        syncDevice(snapshot, deviceCode, context, request);
        syncDrives(snapshot, deviceCode, context);
        syncMagazines(snapshot, deviceCode, context);
        syncDiscs(snapshot, context);
        syncRobots(snapshot, deviceCode, context);
        return context;
    }

    private void syncDevice(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context, DeviceResourceSyncRequest request) {
        DevicePO device = DevicePO.builder()
                .id(snapshot.getDeviceId())
                .deviceCode(deviceCode)
                .deviceName(snapshot.getDeviceName())
                .host(request.getHost())
                .port(request.getPort())
                .status("ONLINE")
                .build();
        DeviceResourceRepository.UpsertResult result = deviceResourceRepository.upsertDevice(device);
        context.statusCounts.merge(device.getStatus(), 1L, Long::sum);
        if (result.created()) context.created++;
        else context.updated++;
    }

    private void syncDrives(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (DriveConfig drive : safeList(snapshot.getDrives())) {
            if (drive.getResourceCode() == null || drive.getResourceCode().isBlank()) continue;
            DrivePO po = DrivePO.builder()
                    .id(idGenerator.generateId())
                    .deviceId(context.getDeviceId())
                    .driveCode(drive.getResourceCode())
                    .driveName(drive.getResourceCode())
                    .status(normalizeStatus(drive.getStatus()).name())
                    .build();
            DeviceResourceRepository.UpsertResult result = deviceResourceRepository.upsertDrive(po);
            context.driveIds.add(result.resourceId());
            context.statusCounts.merge(po.getStatus(), 1L, Long::sum);
            if (result.created()) context.created++;
            else context.updated++;
        }
    }

    private void syncMagazines(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (MagazineConfig magazine : safeList(snapshot.getMagazines())) {
            if (magazine.getResourceCode() == null || magazine.getResourceCode().isBlank()) continue;
            MagazinePO po = MagazinePO.builder()
                    .id(idGenerator.generateId())
                    .deviceId(context.getDeviceId())
                    .magazineCode(magazine.getResourceCode())
                    .magazineName(magazine.getResourceCode())
                    .status(normalizeStatus(magazine.getStatus()).name())
                    .build();
            DeviceResourceRepository.UpsertResult result = deviceResourceRepository.upsertMagazine(po);
            context.magazineIds.add(result.resourceId());
            context.magazineCodeToId.put(magazine.getResourceCode(), result.resourceId());
            context.statusCounts.merge(po.getStatus(), 1L, Long::sum);
            if (result.created()) context.created++;
            else context.updated++;
        }
    }

    private void syncDiscs(DeviceConfigSnapshot snapshot, SyncContext context) {
        for (SlotConfig slot : safeList(snapshot.getSlots())) {
            String discCode = slot.getLoadedDiscCode();
            if (discCode == null || discCode.isBlank()) continue;
            String magCode = slot.getMagazineCode();
            Long magazineId = magCode != null ? context.magazineCodeToId.get(magCode) : null;
            DiscPO po = DiscPO.builder()
                    .id(idGenerator.generateId())
                    .deviceId(context.getDeviceId())
                    .magazineId(magazineId)
                    .discNo(discCode)
                    .status(normalizeStatus(slot.getStatus()).name())
                    .writable(1)
                    .build();
            DeviceResourceRepository.UpsertResult result = deviceResourceRepository.upsertDisc(po);
            context.discIds.add(result.resourceId());
            context.statusCounts.merge(po.getStatus(), 1L, Long::sum);
            if (result.created()) context.created++;
            else context.updated++;
        }
    }

    private void syncRobots(DeviceConfigSnapshot snapshot, String deviceCode, SyncContext context) {
        for (RobotConfig robot : safeList(snapshot.getRobots())) {
            if (robot.getResourceCode() == null || robot.getResourceCode().isBlank()) continue;
            RobotPO po = RobotPO.builder()
                    .id(idGenerator.generateId())
                    .deviceId(context.getDeviceId())
                    .robotCode(robot.getResourceCode())
                    .robotName(robot.getResourceCode())
                    .status(normalizeStatus(robot.getStatus()).name())
                    .build();
            DeviceResourceRepository.UpsertResult result = deviceResourceRepository.upsertRobot(po);
            context.robotIds.add(result.resourceId());
            context.statusCounts.merge(po.getStatus(), 1L, Long::sum);
            if (result.created()) context.created++;
            else context.updated++;
        }
    }

    private ResourceStatus normalizeStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) return ResourceStatus.IDLE;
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

    private void validate(DeviceResourceSyncRequest request) {
        if (request == null) throw new IllegalArgumentException("Sync request must not be null");
        if (request.getHost() == null || request.getHost().isBlank()) throw new IllegalArgumentException("Device host must not be blank");
        if (request.getPort() == null || request.getPort() <= 0) throw new IllegalArgumentException("Device port must be positive");
    }

    private String firstText(String... values) {
        return Stream.of(values).filter(Objects::nonNull).map(String::trim).filter(v -> !v.isEmpty()).findFirst().orElse(null);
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
        private final java.util.List<Long> robotIds = new java.util.ArrayList<>();
        private final java.util.List<Long> driveIds = new java.util.ArrayList<>();
        private final java.util.List<Long> magazineIds = new java.util.ArrayList<>();
        private final java.util.List<Long> discIds = new java.util.ArrayList<>();
        private final Map<String, Long> magazineCodeToId = new LinkedHashMap<>();
        private int created;
        private int updated;
        private final Map<String, Long> statusCounts = new LinkedHashMap<>();

        private SyncContext(DeviceConfigSnapshot snapshot, Long deviceId, String deviceCode) {
            this.snapshot = snapshot;
            this.deviceId = deviceId;
            this.deviceCode = deviceCode;
        }

        public DeviceConfigSnapshot getSnapshot() { return snapshot; }
        public Long getDeviceId() { return deviceId; }
        public String getDeviceCode() { return deviceCode; }
        public java.util.List<Long> getRobotIds() { return robotIds; }
        public java.util.List<Long> getDriveIds() { return driveIds; }
        public java.util.List<Long> getMagazineIds() { return magazineIds; }
        public java.util.List<Long> getDiscIds() { return discIds; }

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
