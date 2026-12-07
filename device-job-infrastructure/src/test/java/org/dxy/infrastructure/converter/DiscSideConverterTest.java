package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSideStatus;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.type.po.DiscSidePO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiscSideConverterTest {

    private final DiscSideConverter converter = new DiscSideConverter();

    @Test
    void roundTripPreservesSideState() {
        DiscSide side = DiscSide.create(
                DiscSideId.builder().value(1L).build(),
                DiscId.builder().value(2L).build(),
                SideType.A,
                DiscModel.BD_R_200G);
        side.addUsedCapacity(1_000L);
        side.disable();

        DiscSidePO po = converter.toPO(side);
        DiscSide restored = converter.toDomain(po);

        assertEquals("A", po.getSide());
        assertEquals(100_000_000_000L, po.getCapacity());
        assertEquals(90_000_000_000L, po.getUsableCapacity());
        assertEquals(DiscSideStatus.WRITING.name(), po.getStatus());
        assertEquals(side.getDiscSideId(), restored.getDiscSideId());
        assertEquals(side.getDiscId(), restored.getDiscId());
        assertEquals(side.getSide(), restored.getSide());
        assertEquals(side.getCapacity(), restored.getCapacity());
        assertEquals(side.getUsableCapacity(), restored.getUsableCapacity());
        assertEquals(side.getUsedCapacity(), restored.getUsedCapacity());
        assertEquals(side.getStatus(), restored.getStatus());
        assertEquals(side.isDisabled(), restored.isDisabled());
    }

    @Test
    void roundTripPreservesClosedStatus() {
        DiscSide side = DiscSide.create(
                DiscSideId.builder().value(1L).build(),
                DiscId.builder().value(2L).build(),
                SideType.B,
                DiscModel.BD_R_200G);
        side.addUsedCapacity(1_000L);
        side.close();

        DiscSide restored = converter.toDomain(converter.toPO(side));

        assertEquals(DiscSideStatus.CLOSED, restored.getStatus());
        assertEquals(SideType.B, restored.getSide());
    }
}
