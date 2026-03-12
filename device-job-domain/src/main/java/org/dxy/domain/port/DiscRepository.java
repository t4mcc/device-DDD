package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.DiscAggregate;
import org.dxy.domain.model.vo.id.DiscId;

public interface DiscRepository {
    DiscAggregate getById(DiscId discId);
}
