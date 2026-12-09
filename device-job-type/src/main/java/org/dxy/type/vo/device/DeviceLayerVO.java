package org.dxy.type.vo.device;

import lombok.Builder;

import java.util.List;

/**
 * 转筒层节点。
 *
 * @param layerIndex 层序号，从 1 开始
 * @param magazines  层内盘匣
 */
@Builder
public record DeviceLayerVO(
        int layerIndex,
        List<DeviceMagazineVO> magazines
) {
}
