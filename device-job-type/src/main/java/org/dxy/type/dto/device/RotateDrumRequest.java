package org.dxy.type.dto.device;

/** 转筒旋转请求 */
public record RotateDrumRequest(Long deviceId, Integer column) {
}
