package org.dxy.domain.model.vo;

import lombok.Builder;

/** 光驱扫描返回的介质识别结果。 */
@Builder
public record DiscScanResult(
        boolean success,
        String errorCode,
        String message,
        DiscModel model,
        DiscStatus status
) {

    public static DiscScanResult ok(DiscModel model, DiscStatus status) {
        return new DiscScanResult(true, null, null, model, status);
    }

    public static DiscScanResult ok() {
        return ok(null, null);
    }

    public static DiscScanResult fail(String errorCode, String message) {
        return new DiscScanResult(false, errorCode, message, null, null);
    }
}
