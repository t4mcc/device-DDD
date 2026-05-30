package org.dxy.infrastructure.converter;

import org.dxy.type.po.DiscPO;
import org.dxy.domain.model.aggregate.Disc;

public interface DiscMapper {

    Disc toAggregate(DiscPO po);
}
