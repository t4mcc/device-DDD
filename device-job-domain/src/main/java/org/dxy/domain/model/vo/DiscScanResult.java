package org.dxy.domain.model.vo;

import lombok.Builder;

/**
 * 光驱扫描返回的介质识别结果。
 * <p>型号属于物理光盘，介质状态作用于当前朝上盘面。</p>
 */
@Builder
public record DiscScanResult(
        boolean success,
        String errorCode,
        String message,
        DiscModel model,
        DiscSideStatus sideStatus
) {

    public static DiscScanResult ok(DiscModel model, DiscSideStatus sideStatus) {
        return new DiscScanResult(true, null, null, model, sideStatus);
    }

    public static DiscScanResult ok() {
        return ok(null, null);
    }

    public static DiscScanResult fail(String errorCode, String message) {
        return new DiscScanResult(false, errorCode, message, null, null);
    }
}
