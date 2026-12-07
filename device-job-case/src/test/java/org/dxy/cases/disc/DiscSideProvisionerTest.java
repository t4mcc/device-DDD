package org.dxy.cases.disc;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DiscSideProvisionerTest {

    private final DiscSideRepository repository = mock(DiscSideRepository.class);
    private final IdGenerator idGenerator = mock(IdGenerator.class);
    private final DiscSideProvisioner provisioner = new DiscSideProvisioner(repository, idGenerator);

    private Disc disc(DiscModel model) {
        DiscLocation.InMagazineSlot home = new DiscLocation.InMagazineSlot(
                MagazineId.builder().value(1L).build(), 1);
        Disc disc = Disc.create(DiscId.builder().value(1L).build(), "DISC-1",
                DeviceId.builder().value(1L).build(), home);
        disc.confirmSpec(model);
        return disc;
    }

    @Test
    void createsBothSidesForDoubleSidedModel() {
        Disc disc = disc(DiscModel.BD_R_200G);
        when(repository.listByDiscId(disc.getDiscId())).thenReturn(List.of());
        when(idGenerator.generateId()).thenReturn(100L, 101L);

        List<DiscSide> sides = provisioner.ensureSides(disc);

        assertEquals(2, sides.size());
        assertEquals(List.of(SideType.A, SideType.B), sides.stream().map(DiscSide::getSide).toList());
        verify(repository, times(2)).save(any(DiscSide.class));
    }

    @Test
    void createsOnlyMissingSide() {
        Disc disc = disc(DiscModel.BD_R_200G);
        DiscSide existingA = DiscSide.create(DiscSideId.builder().value(10L).build(),
                disc.getDiscId(), SideType.A, DiscModel.BD_R_200G);
        when(repository.listByDiscId(disc.getDiscId())).thenReturn(List.of(existingA));
        when(idGenerator.generateId()).thenReturn(101L);

        List<DiscSide> sides = provisioner.ensureSides(disc);

        assertEquals(2, sides.size());
        ArgumentCaptor<DiscSide> captor = ArgumentCaptor.forClass(DiscSide.class);
        verify(repository, times(1)).save(captor.capture());
        assertEquals(SideType.B, captor.getValue().getSide());
    }

    @Test
    void secondCallIsIdempotent() {
        Disc disc = disc(DiscModel.BD_R_25G);
        when(repository.listByDiscId(disc.getDiscId())).thenReturn(List.of());
        when(idGenerator.generateId()).thenReturn(100L);

        List<DiscSide> created = provisioner.ensureSides(disc);
        when(repository.listByDiscId(disc.getDiscId())).thenReturn(created);
        provisioner.ensureSides(disc);

        verify(repository, times(1)).save(any(DiscSide.class));
        assertTrue(created.get(0).isWritable());
    }
}
