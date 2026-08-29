package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;

public interface DiscRepository {

    Disc getById(DiscId discId);

    void save(Disc disc);
}
