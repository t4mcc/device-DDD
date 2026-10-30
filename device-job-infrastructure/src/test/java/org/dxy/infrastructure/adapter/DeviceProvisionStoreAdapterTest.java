package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.DeviceCompositionFactory;
import org.dxy.infrastructure.converter.DeviceConverter;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceProvisionStoreAdapterTest {

    private DeviceService deviceService;
    private DriveService driveService;
    private MagazineService magazineService;
    private DiscService discService;
    private DeviceProvisionStoreAdapter adapter;

    @BeforeEach
    void setUp() {
        deviceService = mock(DeviceService.class);
        driveService = mock(DriveService.class);
        magazineService = mock(MagazineService.class);
        discService = mock(DiscService.class);
        adapter = new DeviceProvisionStoreAdapter(
                deviceService, driveService, magazineService, discService,
                new DeviceConverter(), new DriveConverter(),
                new MagazineConverter(), new DiscConverter());
    }

    @Test
    void 只做plan到PO的批量保存并写入设备名称() {
        DeviceCompositionFactory factory = new DeviceCompositionFactory(new SequenceGenerator());
        DeviceComposition plan = factory.create(
                DeviceId.builder().value(1L).build(), "10.0.0.1", 9000, DeviceModel.CDL_300);

        adapter.save(plan, "设备A");

        ArgumentCaptor<org.dxy.type.po.DevicePO> deviceCaptor =
                ArgumentCaptor.forClass(org.dxy.type.po.DevicePO.class);
        verify(deviceService).saveOrUpdate(deviceCaptor.capture());
        assertEquals("设备A", deviceCaptor.getValue().getDeviceName());

        ArgumentCaptor<Collection<DrivePO>> driveCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(driveService).saveBatch(driveCaptor.capture(), anyInt());
        assertEquals(2, driveCaptor.getValue().size());

        ArgumentCaptor<Collection<MagazinePO>> magazineCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(magazineService).saveBatch(magazineCaptor.capture(), anyInt());
        assertEquals(120, magazineCaptor.getValue().size());

        ArgumentCaptor<Collection<DiscPO>> discCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(discService).saveBatch(discCaptor.capture(), anyInt());
        assertEquals(1440, discCaptor.getValue().size());
    }

    @Test
    void 已有资源判断只看magazine() {
        when(magazineService.count(any())).thenReturn(1L);

        assertTrue(adapter.hasResources(DeviceId.builder().value(1L).build()));
    }

    private static final class SequenceGenerator implements org.dxy.domain.port.repository.IdGenerator {
        private final AtomicLong value = new AtomicLong(10_000);

        @Override
        public Long generateId() {
            return value.incrementAndGet();
        }
    }
}
