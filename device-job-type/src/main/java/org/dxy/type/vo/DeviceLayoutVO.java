package org.dxy.type.vo;

import lombok.Builder;

/** 设备空间布局视图（前端据此渲染 3D 几何与控件） */
@Builder
public record DeviceLayoutVO(
        /** 列数（转筒圆周均分的列，控件 Col 1..N） */
        Integer columns,
        /** 层数（垂直方向，机械手目标层） */
        Integer layers,
        /** 每层盘匣数 */
        Integer magazinesPerLayer,
        /** 每个盘匣的槽位数（可放盘片数） */
        Integer slotsPerMagazine,
        /** 光驱数量（抽片/刻录控件数量） */
        Integer drives
) {
}
