package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.SlotAggregate;
import org.dxy.domain.model.vo.id.SlotId;

public interface SlotRepository {
    SlotAggregate getById(SlotId slotId);
}
