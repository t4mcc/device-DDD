package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Component;

@Component
public class DiscMapperImpl implements DiscMapper {
    @Override
    public Disc toAggregate(DiscPO po) {
        return new Disc(
            new DiscId(po.getId()),
            DiscStatus.AVAILABLE,
            null
        );
    }
}
