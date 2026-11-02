package org.dxy.type.vo;

import lombok.Builder;

/** 转筒视图：配置 + 运行状态。 */
@Builder
public record DrumVO(
        /** 设备ID */
        Long deviceId,
        /** 列数 */
        Integer columns,
        /** 层数 */
        Integer layers,
        /** 每层盘匣数 */
        Integer magazinesPerLayer,
        /** 每个盘匣槽位数 */
        Integer slotsPerMagazine,
        /** 转筒状态：ROTATING / LOCKED */
        String status,
        /** 当前对准机械手的列（1 基） */
        Integer currentColumn
) {
}
