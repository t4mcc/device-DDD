package org.dxy.domain.model.aggregate;

import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.magazine.SlotOccupiedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.MagazineOpenState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MagazineTest {

    private Magazine magazine() {
        return Magazine.create(MagazineId.builder().value(1L).build(), 1, 2, 1);
    }

    @Test
    void openCloseTogglesState() {
        Magazine magazine = magazine();
        TaskId taskId = TaskId.builder().value(100L).build();

        magazine.open(taskId);
        assertEquals(MagazineOpenState.OPEN, magazine.getOpenState());

        magazine.close(taskId);
        assertEquals(MagazineOpenState.CLOSED, magazine.getOpenState());
    }

    @Test
    void occupyThenReleaseSlot() {
        Magazine magazine = magazine();
        TaskId taskId = TaskId.builder().value(100L).build();
        DiscId discId = DiscId.builder().value(10L).build();

        magazine.occupySlot(taskId, 3, discId);
        assertEquals(discId, magazine.getSlots().get(3));

        magazine.releaseSlot(taskId, 3);
        assertNull(magazine.getSlots().get(3));

        assertTrue(magazine.pullEvents().stream().anyMatch(e -> e instanceof SlotOccupiedEvent));
    }

    @Test
    void slotIsUnique() {
        Magazine magazine = magazine();
        TaskId taskId = TaskId.builder().value(100L).build();

        magazine.occupySlot(taskId, 3, DiscId.builder().value(10L).build());
        assertThrows(IllegalStateException.class,
                () -> magazine.occupySlot(taskId, 3, DiscId.builder().value(11L).build()));
    }
}
