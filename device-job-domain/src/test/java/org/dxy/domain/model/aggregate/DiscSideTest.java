package org.dxy.domain.model.aggregate;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSideStatus;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscSideTest {

    private static final DiscId DISC_ID = DiscId.builder().value(1L).build();
    private static final DiscSideId SIDE_ID = DiscSideId.builder().value(2L).build();

    @Test
    void createUsesPerSideCapacity() {
        DiscSide side = DiscSide.create(SIDE_ID, DISC_ID, SideType.A, DiscModel.BD_R_25G);

        assertEquals(25_000_000_000L, side.getCapacity());
        assertEquals(22_000_000_000L, side.getUsableCapacity());
        assertEquals(DiscSideStatus.UNUSED, side.getStatus());
        assertTrue(side.isWritable());
    }

    @Test
    void writeTransitionsToWritingAndFull() {
        DiscSide side = DiscSide.create(SIDE_ID, DISC_ID, SideType.A, DiscModel.BD_R_25G);

        side.addUsedCapacity(1_000L);
        assertEquals(DiscSideStatus.WRITING, side.getStatus());

        side.addUsedCapacity(side.remainingCapacity());
        assertEquals(DiscSideStatus.FULL, side.getStatus());
        assertFalse(side.isWritable());
    }

    @Test
    void closePreventsFurtherWrites() {
        DiscSide side = DiscSide.create(SIDE_ID, DISC_ID, SideType.A, DiscModel.BD_R_25G);
        side.addUsedCapacity(1_000L);

        side.close();

        assertEquals(DiscSideStatus.CLOSED, side.getStatus());
        assertTrue(side.isClosed());
        assertThrows(DomainException.class, () -> side.addUsedCapacity(1L));
    }

    @Test
    void abnormalCanReset() {
        DiscSide side = DiscSide.create(SIDE_ID, DISC_ID, SideType.A, DiscModel.BD_R_25G);
        side.addUsedCapacity(1_000L);
        side.markAbnormal();

        assertEquals(DiscSideStatus.ABNORMAL, side.getStatus());
        side.reset();

        assertEquals(DiscSideStatus.UNUSED, side.getStatus());
    }

    @Test
    void closedCannotReturnToWriting() {
        DiscSide closed = DiscSide.load(SIDE_ID, DISC_ID, SideType.A,
                25_000_000_000L, 22_000_000_000L, 1_000L, DiscSideStatus.CLOSED, false);

        assertThrows(DomainException.class, () -> closed.transitionTo(DiscSideStatus.WRITING));
    }

    @Test
    void disabledSideIsNotWritable() {
        DiscSide side = DiscSide.create(SIDE_ID, DISC_ID, SideType.A, DiscModel.BD_R_25G);
        side.disable();

        assertFalse(side.isWritable());

        side.enable();
        assertTrue(side.isWritable());
    }
}
