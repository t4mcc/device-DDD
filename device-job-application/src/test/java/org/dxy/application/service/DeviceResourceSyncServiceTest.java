package org.dxy.application.service;

import org.dxy.application.port.DeviceConfigProvider;
import org.dxy.application.port.DeviceResourceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.dto.device.DeviceConfigSnapshot;
import org.dxy.type.dto.device.DeviceConnection;
import org.dxy.type.dto.device.DeviceResourceSyncRequest;
import org.dxy.type.dto.device.DeviceResourceSyncResult;
import org.dxy.type.dto.device.DriveConfig;
import org.dxy.type.dto.device.MagazineConfig;
import org.dxy.type.dto.device.RobotConfig;
import org.dxy.type.dto.device.SlotConfig;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceResourceSyncServiceTest {

    @Test
    void syncCreatesDeviceResourcesFromSnapshot() {
        RecordingRepository repository = new RecordingRepository(true);
        DeviceResourceSyncService service = new DeviceResourceSyncService(new StubProvider(false), repository, new SequenceIdGenerator());

        DeviceResourceSyncResult result = service.sync(DeviceResourceSyncRequest.builder()
                .deviceCode("DEV-1")
                .host("127.0.0.1")
                .port(9000)
                .build());

        assertEquals(1, result.getDriveCount());
        assertEquals(1, result.getMagazineCount());
        assertEquals(1, result.getSlotCount());
        assertEquals(1, result.getRobotCount());
        assertEquals(3, result.getCreatedCount());
        assertEquals(0, result.getUpdatedCount());
        assertEquals(1, repository.devices.size());
        assertEquals("DEV-1", repository.devices.get(0).getDeviceCode());
        assertEquals(1, repository.drives.size());
        assertEquals("DRIVE-1", repository.drives.get(0).getDriveCode());
    }

    @Test
    void syncUpdatesExistingResourcesIdempotently() {
        RecordingRepository repository = new RecordingRepository(false);
        DeviceResourceSyncService service = new DeviceResourceSyncService(new StubProvider(false), repository, new SequenceIdGenerator());

        DeviceResourceSyncResult result = service.sync(DeviceResourceSyncRequest.builder()
                .deviceCode("DEV-1")
                .host("127.0.0.1")
                .port(9000)
                .build());

        assertEquals(0, result.getCreatedCount());
        assertEquals(3, result.getUpdatedCount());
    }

    @Test
    void syncDoesNotPersistWhenDeviceConfigReadFails() {
        RecordingRepository repository = new RecordingRepository(true);
        DeviceResourceSyncService service = new DeviceResourceSyncService(new StubProvider(true), repository, new SequenceIdGenerator());

        assertThrows(IllegalStateException.class, () -> service.sync(DeviceResourceSyncRequest.builder()
                .deviceCode("DEV-1")
                .host("127.0.0.1")
                .port(9000)
                .build()));
        assertTrue(repository.devices.isEmpty());
    }

    private static class StubProvider implements DeviceConfigProvider {
        private final boolean fail;

        private StubProvider(boolean fail) {
            this.fail = fail;
        }

        @Override
        public DeviceConfigSnapshot getDeviceConfig(DeviceConnection connection) {
            if (fail) throw new IllegalStateException("read failed");
            return DeviceConfigSnapshot.builder()
                    .deviceCode(connection.getDeviceCode())
                    .drives(List.of(DriveConfig.builder().resourceCode("DRIVE-1").index(1).status("IDLE").build()))
                    .magazines(List.of(MagazineConfig.builder().resourceCode("MAGAZINE-1").index(1).status("IDLE").build()))
                    .slots(List.of(SlotConfig.builder().resourceCode("SLOT-1").magazineCode("MAGAZINE-1").index(1).status("OCCUPIED").build()))
                    .robots(List.of(RobotConfig.builder().resourceCode("ROBOT-1").index(1).status("BUSY").build()))
                    .collectedAt(LocalDateTime.now())
                    .build();
        }
    }

    private static class RecordingRepository implements DeviceResourceRepository {
        private final boolean created;
        private final List<DevicePO> devices = new ArrayList<>();
        private final List<DrivePO> drives = new ArrayList<>();
        private final List<MagazinePO> magazines = new ArrayList<>();

        private RecordingRepository(boolean created) {
            this.created = created;
        }

        @Override
        public UpsertResult upsertDevice(DevicePO device) {
            devices.add(device);
            return new UpsertResult(created, device.getId());
        }

        @Override
        public UpsertResult upsertDrive(DrivePO drive) {
            drives.add(drive);
            return new UpsertResult(created, drive.getId());
        }

        @Override
        public UpsertResult upsertMagazine(MagazinePO magazine) {
            magazines.add(magazine);
            return new UpsertResult(created, magazine.getId());
        }
    }

    private static class SequenceIdGenerator implements IdGenerator {
        private long nextId = 1L;

        @Override
        public Long generateId() {
            return nextId++;
        }
    }
}
