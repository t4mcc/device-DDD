package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.po.DiscPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Disc 聚合 ↔ DiscPO
 */
@Component
public class DiscConverter {

    public DiscPO toPO(Disc disc) {
        DiscPosition home = disc.getHomeLocation();
        DiscPosition cur = disc.getCurrentLocation();
        return DiscPO.builder()
                .id(disc.getDiscId().value())
                .discCode(disc.getDiscCode())
                .homeColumn(home != null ? home.column() : null)
                .homeLayer(home != null ? home.layer() : null)
                .homeSlot(home != null ? home.slot() : null)
                .homeDiscIndex(home != null ? home.discIndex() : null)
                .status(disc.getStatus() != null ? disc.getStatus().name() : null)
                .curColumn(cur != null ? cur.column() : null)
                .curLayer(cur != null ? cur.layer() : null)
                .curSlot(cur != null ? cur.slot() : null)
                .curDiscIndex(cur != null ? cur.discIndex() : null)
                .currentDriveId(disc.getCurrentDriveId() != null ? disc.getCurrentDriveId().value() : null)
                .deviceId(disc.getDeviceId())
                .build();
    }

    public Disc toDomain(DiscPO po) {
        if (po == null) {
            return null;
        }
        DiscPosition home = po.getHomeColumn() == null ? null
                : DiscPosition.builder().column(po.getHomeColumn()).layer(po.getHomeLayer())
                .slot(po.getHomeSlot()).discIndex(po.getHomeDiscIndex()).build();
        DiscPosition cur = po.getCurColumn() == null ? null
                : DiscPosition.builder().column(po.getCurColumn()).layer(po.getCurLayer())
                .slot(po.getCurSlot()).discIndex(po.getCurDiscIndex()).build();
        return Disc.load(
                DiscId.builder().value(po.getId()).build(),
                po.getDiscCode(),
                home,
                po.getStatus() != null ? DiscStatus.valueOf(po.getStatus()) : DiscStatus.IN_LIBRARY,
                cur,
                po.getCurrentDriveId() != null ? DriveId.builder().value(po.getCurrentDriveId()).build() : null,
                po.getDeviceId()
        );
    }
}
