package org.dxy.type.dto.device;

/** 机械手抓盘请求：从指定列/层/盘匣/盘位抓取 */
public record PickDiscRequest(
        /** 设备ID */
        Long deviceId,
        /** 机械手ID */
        Long robotId,
        /** 列（1 基） */
        Integer column,
        /** 层（1 基） */
        Integer layer,
        /** 盘匣（1 基，同层自上而下） */
        Integer slot,
        /** 盘位（1 基，匣内自上而下） */
        Integer discIndex
) {
}
