package org.dxy.type.vo.device;

import lombok.Builder;

/**
 * 盘匣槽位节点；没有光盘时 {@code disc} 为空。
 *
 * @param position 槽位序号，从 1 开始
 * @param state    槽位状态：OCCUPIED / EMPTY
 * @param disc     所在光盘
 */
@Builder
public record DeviceSlotVO(
        int position,
        String state,
        DeviceDiscVO disc
) {
}
