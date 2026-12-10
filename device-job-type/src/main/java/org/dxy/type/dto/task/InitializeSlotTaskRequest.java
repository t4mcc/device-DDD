package org.dxy.type.dto.task;

/**
 * 初始化盘匣槽位任务请求。
 *
 * @param deviceId   设备标识，可选；缺省时由盘匣反推
 * @param magazineId 盘匣标识
 * @param slotIndex  槽位号，从 1 开始
 */
public record InitializeSlotTaskRequest(
        Long deviceId,
        Long magazineId,
        Integer slotIndex
) {
}
