package org.dxy.infrastructure.adapter;

import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.MagazinePO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceProvisionAdapterTest {

    private MagazineService magazineService;
    private DiscService discService;
    private DeviceProvisionAdapter adapter;

    @BeforeEach
    void setUp() {
        magazineService = mock(MagazineService.class);
        discService = mock(DiscService.class);
        when(magazineService.count(any())).thenReturn(0L);

        AtomicLong sequence = new AtomicLong(10_000);
        IdGenerator idGenerator = sequence::incrementAndGet;

        adapter = new DeviceProvisionAdapter(
                mock(DeviceRepository.class),
                mock(DriveRepository.class),
                magazineService,
                discService,
                new MagazineConverter(),
                new DiscConverter(),
                idGenerator);
    }

    @Test
    void 两台设备资源ID不重叠且归属正确() {
        adapter.provision(1L, "10.0.0.1", 9000, DeviceModel.CDL_300);
        adapter.provision(2L, "10.0.0.2", 9001, DeviceModel.CDL_300);

        ArgumentCaptor<Collection<MagazinePO>> magazineCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(magazineService, times(2)).saveBatch(magazineCaptor.capture(), anyInt());
        List<MagazinePO> magazines = magazineCaptor.getAllValues().stream()
                .flatMap(Collection::stream).toList();
        assertEquals(240, magazines.size());
        assertEquals(120, magazines.stream().filter(m -> Long.valueOf(1L).equals(m.getDeviceId())).count());
        assertEquals(120, magazines.stream().filter(m -> Long.valueOf(2L).equals(m.getDeviceId())).count());
        Set<Long> magazineIds = new HashSet<>();
        magazines.forEach(m -> magazineIds.add(m.getId()));
        assertEquals(240, magazineIds.size());

        ArgumentCaptor<Collection<DiscPO>> discCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(discService, times(2)).saveBatch(discCaptor.capture(), anyInt());
        List<DiscPO> discs = discCaptor.getAllValues().stream()
                .flatMap(Collection::stream).toList();
        assertEquals(2880, discs.size());
        Set<Long> discIds = new HashSet<>();
        discs.forEach(d -> discIds.add(d.getId()));
        assertEquals(2880, discIds.size());
    }
}
