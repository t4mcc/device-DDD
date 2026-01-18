package org.dxy.domain.constant;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 资源事件类型枚举
 */
@Getter
@AllArgsConstructor
public enum ResourceEventType {
    /** 资源上线 */
    ONLINE("online", "资源上线"),

    /** 资源下线 */
    OFFLINE("offline", "资源下线"),

    /** 资源空闲 */
    IDLE("idle", "资源空闲"),

    /** 资源忙碌 */
    BUSY("busy", "资源忙碌"),

    /** 资源故障 */
    FAULT("fault", "资源故障");

    private final String code;
    private final String description;
}
