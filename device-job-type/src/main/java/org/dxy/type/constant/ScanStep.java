package org.dxy.type.constant;

/**
 * 扫描流程步骤
 */
public enum ScanStep {
    RESERVED,      // 资源已锁定
    MOVED,         // 光盘已移入光驱
    SCANNED,       // 扫描已完成
    RETURNED       // 光盘已归位，光驱已释放
}
