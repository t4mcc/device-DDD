package org.dxy.type.constant;

/**
 * @ description: 流程步骤（Process Manager 流程实例的步骤定义）
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
public enum BurnStep {
    RESERVED,      // 资源已锁定
    MOVED,         // 光盘已移入光驱
    BURNED,        // 数据已写入
    RETURNED       // 光盘已归位，光驱已释放
}
