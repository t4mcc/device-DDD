package org.dxy.type.vo;

import lombok.Builder;

/**
 * 统一流程只读视图。
 */
@Builder
public record ProcessRecordVO(
        Long processId,
        Long taskId,
        String processType,
        String status,
        Long discId,
        Long driveId,
        Long logicalDiscId,
        Long deviceId
) {
}
