package org.dxy.type.vo;

import lombok.Builder;

/** 转筒状态视图：当前对准机械手的列 */
@Builder
public record DrumStatusVO(
        Long deviceId,
        String drumStatus,
        Integer currentColumn,
        Integer columnCount
) {
}
