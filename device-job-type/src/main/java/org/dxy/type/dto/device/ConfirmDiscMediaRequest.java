package org.dxy.type.dto.device;

import java.util.List;

/** 批量人工确认光盘介质请求。 */
public record ConfirmDiscMediaRequest(
        List<Long> discIds,
        String model,
        String status,
        String side
) {
}
