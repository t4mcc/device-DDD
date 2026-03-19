package org.dxy.type.constant;

public enum RobotArmStatus {
    IDLE,           // 空闲中
    MOVING_TO_PICK, // 移动到取盘位置
    PICKING,        // 正在抓取光盘
    MOVING_TO_PLACE,// 移动到放盘位置（光驱或存储区）
    PLACING,        // 正在放置光盘
    ERROR           // 出现异常/故障
}
