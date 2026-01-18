package org.dxy.domain.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @ description: 设备资源能力枚举
 * @ author: dxy
 * @ createTime: 2026/1/18 17:42
 */
/**
 * 设备资源能力枚举
 */
@Getter
@AllArgsConstructor
public enum Capability {
    BURN("burn", "刻录能力"),
    LOAD_DISC("loadDisc", "加载光盘"),
    UNLOAD_DISC("unloadDisc", "弹出光盘"),
    FLIP_DISC("flipDisc", "翻转光盘"),
    MOVE_TRAY("moveTray", "移动抽屉"),
    HOLD_DISC("holdDisc", "保持光盘"),
    MANIPULATE("manipulate", "机械手操作能力");
    private final String code;
    private final String description;
}