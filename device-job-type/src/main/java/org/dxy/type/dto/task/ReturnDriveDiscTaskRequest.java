package org.dxy.type.dto.task;

/** 光驱一键还盘请求：只使用光驱 ID，光盘由应用层按光驱当前盘解析。 */
public record ReturnDriveDiscTaskRequest(Long driveId) {
}
