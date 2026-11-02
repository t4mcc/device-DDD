package org.dxy.domain.model.vo;

/**
 * 滚筒状态（互锁规则2：机械手抓/放盘时滚筒必须静止锁定）。
 */
public enum DrumStatus {
    /** 旋转中 */
    ROTATING,
    /** 静止锁定（抓/放盘前置） */
    LOCKED
}
