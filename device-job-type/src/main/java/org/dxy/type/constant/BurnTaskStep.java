package org.dxy.type.constant;

import lombok.AllArgsConstructor;

@AllArgsConstructor
public enum BurnTaskStep {

    /**
     * 初始化
     */
    INIT("INIT", "初始化"),

    /**
     * 等待光盘（资源未就绪）
     */
    WAITING_DISC("WAITING_DISC", "等待光盘"),

    /**
     * 光盘移入设备中
     */
    MOVING_DISC_IN("MOVING_DISC_IN", "移盘中（进盘）"),

    /**
     * 刻录中（核心业务）
     */
    BURNING("BURNING", "刻录中"),

    /**
     * 校验刻录结果
     */
    VERIFYING("VERIFYING", "校验中"),

    /**
     * 光盘退出设备（收尾阶段）
     */
    RETURNING("RETURNING", "还盘中"),

    /**
     * 流程正常结束
     */
    COMPLETED("COMPLETED", "已完成"),

    /**
     * 流程异常结束
     */
    FAILED("FAILED", "已失败");

    private final String code;
    private final String desc;

}
