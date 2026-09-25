package org.dxy.infrastructure.ws;

import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 设备定位解析：事件自带 deviceId 优先；其次 disc/drive 反查；无法解析返回 null。
 */
class DeviceIdResolverTest {

    private final DiscService discService = mock(DiscService.class);
    private final DriveService driveService = mock(DriveService.class);
    private final DeviceIdResolver resolver = new DeviceIdResolver(discService, driveService);

    @Test
    void 事件自带deviceId时直接返回() {
        assertThat(resolver.resolve(7L, 100L, 200L)).isEqualTo(7L);
    }

    @Test
    void 无deviceId时按discId反查() {
        when(discService.getById(100L)).thenReturn(DiscPO.builder().id(100L).deviceId(3L).build());

        assertThat(resolver.resolve(null, 100L, null)).isEqualTo(3L);
    }

    @Test
    void 无deviceId时按driveId反查() {
        when(driveService.getById(200L)).thenReturn(DrivePO.builder().id(200L).deviceId(4L).build());

        assertThat(resolver.resolve(null, null, 200L)).isEqualTo(4L);
    }

    @Test
    void 无法反查时返回null() {
        when(discService.getById(999L)).thenReturn(null);

        assertThat(resolver.resolve(null, 999L, null)).isNull();
        assertThat(resolver.resolve(null, null, null)).isNull();
    }
}
