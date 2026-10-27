package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.DeviceComposition;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.port.repository.IdGenerator;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceProvisioningFactoryTest {

    private final DeviceProvisioningFactory factory =
            new DeviceProvisioningFactory(new SequenceGenerator());

    @Test
    void 按型号生成完整结构与槽位关系() {
        DeviceComposition plan = factory.create(
                1L, "设备A", "10.0.0.1", 9000, DeviceModel.CDL_300);

        assertEquals(2, plan.drives().size());
        assertEquals(120, plan.magazines().size());
        assertEquals(1440, plan.discs().size());
        assertEquals("设备A", plan.deviceName());

        Magazine first = plan.magazines().get(0);
        assertEquals(12, first.getSlots().size());
        plan.discs().forEach(disc -> {
            assertTrue(disc.getHomeLocation() instanceof DiscLocation.InMagazineSlot);
            assertEquals(1L, disc.getDeviceId());
        });

        Set<Long> ids = new HashSet<>();
        plan.drives().forEach(d -> ids.add(d.getDriveId().value()));
        plan.magazines().forEach(m -> ids.add(m.getMagazineId().value()));
        plan.discs().forEach(d -> ids.add(d.getDiscId().value()));
        assertEquals(2 + 120 + 1440, ids.size());
    }

    @Test
    void 仅重新注册时不生成资源() {
        DeviceComposition plan = factory.create(
                1L, "设备A", "10.0.0.1", 9000, DeviceModel.CDL_300, false);

        assertTrue(plan.drives().isEmpty());
        assertTrue(plan.magazines().isEmpty());
        assertTrue(plan.discs().isEmpty());
        assertTrue(plan.device().getDrum() != null);
    }

    private static final class SequenceGenerator implements IdGenerator {
        private final AtomicLong value = new AtomicLong(10_000);

        @Override
        public Long generateId() {
            return value.incrementAndGet();
        }
    }
}
