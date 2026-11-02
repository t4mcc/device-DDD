package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.MagazineOpenState;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Magazine 聚合 ↔ MagazinePO。
 */
@Component
public class MagazineConverter {

    public MagazinePO toPO(Magazine magazine) {
        return MagazinePO.builder()
                .id(magazine.getMagazineId().value())
                .deviceId(magazine.getDeviceId() != null ? magazine.getDeviceId().value() : null)
                .columnNo(magazine.getColumn())
                .layerNo(magazine.getLayer())
                .magazineNo(magazine.getMagazineNo())
                .openState(magazine.getOpenState() != null ? magazine.getOpenState().name() : null)
                .build();
    }

    public Magazine toDomain(MagazinePO po) {
        if (po == null) {
            return null;
        }
        return Magazine.load(
                po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null,
                MagazineId.builder().value(po.getId()).build(),
                po.getColumnNo(),
                po.getLayerNo(),
                po.getMagazineNo(),
                po.getOpenState() != null ? MagazineOpenState.valueOf(po.getOpenState()) : MagazineOpenState.CLOSED
        );
    }
}
