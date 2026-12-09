package org.dxy.type.vo.device;

import lombok.Builder;

import java.util.List;

/**
 * 转筒列节点。
 *
 * @param columnIndex 列序号，从 1 开始
 * @param layers      列内层节点
 */
@Builder
public record DeviceColumnVO(
        int columnIndex,
        List<DeviceLayerVO> layers
) {
}
