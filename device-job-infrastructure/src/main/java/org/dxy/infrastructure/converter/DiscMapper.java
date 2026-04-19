package org.dxy.infrastructure.converter;

import org.dxy.type.po.DiscPo;
import org.dxy.domain.model.aggregate.Disc;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/7 21:15
 */
public interface DiscMapper {

    Disc toAggregate(DiscPo po);
}
