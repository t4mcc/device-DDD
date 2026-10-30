package org.dxy.domain.model;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.IdGenerator;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceProvisioningFactoryTest {

    private final DeviceCompositionFactory factory =
            new DeviceCompositionFactory(new SequenceGenerator());

    @Test
    void 按型号生成完整结构与槽位关系() {
        DeviceComposition plan = factory.create(
                DeviceId.builder().value(1L).build(), "10.0.0.1", 9000, DeviceModel.CDL_300);

        assertEquals(2, plan.drives().size());
        assertEquals(120, plan.magazines().size());
        assertEquals(1440, plan.discs().size());

        Magazine first = plan.magazines().get(0);
        assertEquals(12, plan.discs().stream()
                .filter(disc -> disc.getHomeLocation() instanceof DiscLocation.InMagazineSlot slot
                        && slot.magazineId().equals(first.getMagazineId()))
                .count());
        plan.discs().forEach(disc -> {
            assertTrue(disc.getHomeLocation() instanceof DiscLocation.InMagazineSlot);
            assertEquals(DeviceId.builder().value(1L).build(), disc.getDeviceId());
        });

        Set<Long> ids = new HashSet<>();
        plan.drives().forEach(d -> ids.add(d.getDriveId().value()));
        plan.magazines().forEach(m -> ids.add(m.getMagazineId().value()));
        plan.discs().forEach(d -> ids.add(d.getDiscId().value()));
        assertEquals(2 + 120 + 1440, ids.size());
    }

    private static final class SequenceGenerator implements IdGenerator {
        private final AtomicLong value = new AtomicLong(10_000);

        @Override
        public Long generateId() {
            return value.incrementAndGet();
        }
    }
}
