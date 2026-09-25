package org.dxy.type.dto.device;

/** 关闭盘匣请求 */
public record CloseMagazineRequest(Long deviceId, Long magazineId) {
}
