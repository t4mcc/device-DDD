package org.dxy.domain.model.vo;

/**
 * 已解析的运动目标（由设备型号标定计算）。
 * <p>应用层只负责传递，不解读内部数值。</p>
 */
public record MotionTarget(int z) {
}
