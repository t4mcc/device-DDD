package org.dxy.cases.logicaldisc;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogicalDiscBurnCoordinatorSelectionTest {

    private final DiscLocation.InMagazineSlot home = new DiscLocation.InMagazineSlot(
            MagazineId.builder().value(1L).build(), 1);
    private final Disc disc = Disc.create(DiscId.builder().value(1L).build(), "DISC-1",
            DeviceId.builder().value(1L).build(), home);

    @Test
    void rejectsSideWhenRemainingCapacityIsInsufficient() {
        disc.confirmSpec(DiscModel.BD_R_25G);
        DiscSide side = DiscSide.create(DiscSideId.builder().value(2L).build(),
                disc.getDiscId(), SideType.A, DiscModel.BD_R_25G);
        side.addUsedCapacity(side.getUsableCapacity() - 1_000L);

        assertFalse(LogicalDiscBurnCoordinator.canUse(disc, side, 2_000L));
        assertTrue(LogicalDiscBurnCoordinator.canUse(disc, side, 1_000L));
    }

    @Test
    void rejectsClosedSide() {
        disc.confirmSpec(DiscModel.BD_R_25G);
        DiscSide side = DiscSide.create(DiscSideId.builder().value(2L).build(),
                disc.getDiscId(), SideType.A, DiscModel.BD_R_25G);
        side.close();

        assertFalse(LogicalDiscBurnCoordinator.canUse(disc, side, 1L));
    }

    @Test
    void rejectsSideThatIsNotFaceUp() {
        disc.confirmSpec(DiscModel.BD_R_200G);
        DiscSide sideB = DiscSide.create(DiscSideId.builder().value(2L).build(),
                disc.getDiscId(), SideType.B, DiscModel.BD_R_200G);

        assertFalse(LogicalDiscBurnCoordinator.canUse(disc, sideB, 1L));
    }
}
