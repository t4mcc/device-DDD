package org.dxy.type.vo.device;

import lombok.Builder;

/**
 * 盘匣节点：提供物理位置、槽位统计与开合状态；槽位列表按盘匣单独查询。
 *
 * @param magazineId         盘匣标识
 * @param columnIndex        列序号，从 1 开始
 * @param layerIndex         层序号，从 1 开始
 * @param magazineIndex      层内盘匣序号，从 1 开始
 * @param globalMagazineIndex 全局盘匣序号，从 1 开始
 * @param slotCount          槽位总数
 * @param occupiedCount      已占用槽位数
 * @param openState          开合状态
 */
@Builder
public record DeviceMagazineVO(
        Long magazineId,
        int columnIndex,
        int layerIndex,
        int magazineIndex,
        int globalMagazineIndex,
        int slotCount,
        int occupiedCount,
        String openState
) {
}
