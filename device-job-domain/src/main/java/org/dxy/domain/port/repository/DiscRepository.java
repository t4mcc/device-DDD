package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.entity.Disc;
import org.dxy.domain.model.vo.id.DiscId;

import java.util.function.Consumer;

public interface DiscRepository {
    Disc getById(DiscId discId);

    Disc findBlankDisc();

    Disc findAndLockBlankDisc(Consumer<Disc> allocateAction);

    void update(Disc disc);
}
