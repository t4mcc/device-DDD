package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.DiscSideStatus;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.type.po.DiscSidePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：DiscSide 聚合 <-> DiscSidePO。
 */
@Component
public class DiscSideConverter {

    public DiscSidePO toPO(DiscSide side) {
        return DiscSidePO.builder()
                .id(side.getDiscSideId().value())
                .discId(side.getDiscId().value())
                .side(side.getSide().name())
                .capacity(side.getCapacity())
                .usableCapacity(side.getUsableCapacity())
                .usedCapacity(side.getUsedCapacity())
                .status(side.getStatus() != null ? side.getStatus().name() : null)
                .disabled(side.isDisabled())
                .build();
    }

    public DiscSide toDomain(DiscSidePO po) {
        if (po == null) {
            return null;
        }
        return DiscSide.load(
                DiscSideId.builder().value(po.getId()).build(),
                DiscId.builder().value(po.getDiscId()).build(),
                SideType.valueOf(po.getSide()),
                po.getCapacity() != null ? po.getCapacity() : 0L,
                po.getUsableCapacity() != null ? po.getUsableCapacity() : 0L,
                po.getUsedCapacity() != null ? po.getUsedCapacity() : 0L,
                po.getStatus() != null ? DiscSideStatus.valueOf(po.getStatus()) : DiscSideStatus.UNUSED,
                Boolean.TRUE.equals(po.getDisabled()));
    }
}
