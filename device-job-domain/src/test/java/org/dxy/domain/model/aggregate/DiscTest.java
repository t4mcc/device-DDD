package org.dxy.domain.model.aggregate;

import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscTest {

    private final DiscLocation.InMagazineSlot home = new DiscLocation.InMagazineSlot(
            MagazineId.builder().value(1L).build(), 1);

    private Disc disc() {
        return Disc.create(DiscId.builder().value(1L).build(), "DISC-1",
                DeviceId.builder().value(1L).build(), home);
    }

    @Test
    void createDefaultsToFaceA() {
        Disc disc = disc();

        assertEquals(SideType.A, disc.getFaceUpSide());
        assertEquals(home, disc.getCurrentLocation());
        assertEquals(0, disc.sideCount());
    }

    @Test
    void singleSidedModelCannotFlip() {
        Disc disc = disc();
        disc.confirmSpec(DiscModel.CD_R);

        assertTrue(disc.isSingleSided());
        assertEquals(SideType.A, disc.getFaceUpSide());
        assertThrows(DomainException.class, () -> disc.confirmFlipped(SideType.B));
    }

    @Test
    void doubleSidedModelFlipsBetweenAAndB() {
        Disc disc = disc();
        disc.confirmSpec(DiscModel.BD_R_200G);

        assertTrue(disc.isDoubleSided());
        assertEquals(2, disc.sideCount());

        disc.confirmFlipped(SideType.B);
        assertEquals(SideType.B, disc.getFaceUpSide());

        disc.confirmFlipped(SideType.A);
        assertEquals(SideType.A, disc.getFaceUpSide());
    }

    @Test
    void flipToSameSideIsRejected() {
        Disc disc = disc();
        disc.confirmSpec(DiscModel.BD_R_200G);

        assertThrows(DomainException.class, () -> disc.confirmFlipped(SideType.A));
    }

    @Test
    void modelSideCountCannotChange() {
        Disc disc = disc();
        disc.confirmSpec(DiscModel.BD_R_200G);

        assertThrows(DomainException.class, () -> disc.confirmSpec(DiscModel.CD_R));
    }

    @Test
    void loadRejectsSingleSidedModelWithFaceB() {
        assertThrows(IllegalArgumentException.class, () -> Disc.load(
                DiscId.builder().value(1L).build(), "DISC-1", null, DiscModel.CD_R,
                home, home, DeviceId.builder().value(1L).build(), SideType.B));
    }
}
