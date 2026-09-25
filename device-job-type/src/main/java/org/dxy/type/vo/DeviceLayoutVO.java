package org.dxy.type.vo;

import lombok.Builder;

/** 设备空间布局视图（前端据此渲染 3D 几何与控件） */
@Builder
public record DeviceLayoutVO(
        Integer columns,
        Integer layers,
        Integer magazinesPerLayer,
        Integer slotsPerMagazine,
        Integer drives
) {
}
