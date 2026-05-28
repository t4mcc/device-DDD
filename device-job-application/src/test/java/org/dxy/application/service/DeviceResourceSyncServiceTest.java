package org.dxy.application.service;

import org.dxy.application.port.DeviceConfigProvider;
import org.dxy.application.port.DeviceResourceRepository;
import org.dxy.domain.port.repository.IdGenerator;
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
        assertEquals(5, result.getCreatedCount());
        assertEquals(0, result.getUpdatedCount());
        assertEquals(5, repository.resources.size());
        assertEquals(ResourceType.DEVICE.name(), repository.resources.get(0).getResourceType());
        assertEquals("DEV-1", repository.resources.get(0).getDeviceCode());
        assertEquals(ResourceType.DRIVE.name(), repository.resources.get(1).getResourceType());
        assertTrue(repository.resources.get(1).getMetadataJson().contains("\"index\":1"));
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
        assertEquals(5, result.getUpdatedCount());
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
        assertTrue(repository.resources.isEmpty());
    }

    private static class StubProvider implements DeviceConfigProvider {
        private final boolean fail;

        private StubProvider(boolean fail) {
            this.fail = fail;
        }

        @Override
        public DeviceConfigSnapshot getDeviceConfig(DeviceConnection connection) {
            if (fail) {
                throw new IllegalStateException("read failed");
            }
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
        private final List<ResourcePO> resources = new ArrayList<>();

        private RecordingRepository(boolean created) {
            this.created = created;
        }

        @Override
        public UpsertResult upsertByDeviceTypeAndCode(ResourcePO resource) {
            resources.add(resource);
            return new UpsertResult(created, resource.getId());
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
