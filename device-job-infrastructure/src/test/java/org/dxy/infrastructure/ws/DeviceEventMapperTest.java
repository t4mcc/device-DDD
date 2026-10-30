package org.dxy.infrastructure.ws;

import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.BurnFailedEvent;
import org.dxy.domain.event.exec.BurnStartedEvent;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.MagazineRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class DeviceEventMapperTest {

    private final DeviceEventMapper mapper = new DeviceEventMapper(mock(MagazineRepository.class));

    @Test
    void 映射刻录开始事件() {
        MappedDeviceEvent mapped = mapper.map(BurnStartedEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .taskId(taskId(10L))
                .discId(DiscId.builder().value(20L).build())
                .driveId(DriveId.builder().value(2L).build())
                .build());

        assertNotNull(mapped);
        assertEquals(DeviceEventMapper.BURN_STARTED, mapped.event());
        assertEquals(1L, mapped.deviceId());
        assertEquals(2L, mapped.driveId());
        assertEquals(20L, mapped.discId());
        assertEquals(10L, mapped.payload().get("taskId"));
        assertEquals(2L, mapped.payload().get("driveId"));
    }

    @Test
    void 映射刻录完成事件() {
        MappedDeviceEvent mapped = mapper.map(BurnCompletedEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .taskId(taskId(11L))
                .discId(DiscId.builder().value(21L).build())
                .driveId(DriveId.builder().value(3L).build())
                .result("SUCCESS")
                .build());

        assertNotNull(mapped);
        assertEquals(DeviceEventMapper.BURN_COMPLETED, mapped.event());
        assertEquals(3L, mapped.driveId());
        assertEquals("SUCCESS", mapped.payload().get("result"));
    }

    @Test
    void 映射刻录失败事件() {
        MappedDeviceEvent mapped = mapper.map(BurnFailedEvent.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .taskId(taskId(12L))
                .discId(DiscId.builder().value(22L).build())
                .driveId(DriveId.builder().value(4L).build())
                .errorCode("BURN_FAILED")
                .reason("刻录机报错")
                .build());

        assertNotNull(mapped);
        assertEquals(DeviceEventMapper.BURN_FAILED, mapped.event());
        assertEquals(4L, mapped.driveId());
        assertEquals("BURN_FAILED", mapped.payload().get("errorCode"));
        assertEquals("刻录机报错", mapped.payload().get("errorReason"));
    }

    private TaskId taskId(Long value) {
        return TaskId.builder().value(value).build();
    }
}
