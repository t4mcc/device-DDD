package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Slot;
import org.dxy.domain.model.vo.id.SlotId;

public interface SlotRepository {
    Slot getById(SlotId slotId);
}
