package org.dxy.type.vo;

import lombok.Builder;

/** 盘匣状态视图 */
@Builder
public record MagazineStatusVO(
        Long magazineId,
        Integer columnNo,
        Integer layerNo,
        String openState,
        String slots
) {
}
