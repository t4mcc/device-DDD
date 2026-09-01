package org.dxy.type.constant;

/**
 * 回迁流程步骤
 */
public enum MigrateStep {
    RESERVED,      // 资源已锁定
    MOVED,         // 光盘已移入光驱
    FETCHED,       // 数据已回迁
    RETURNED       // 光盘已归位，光驱已释放
}
