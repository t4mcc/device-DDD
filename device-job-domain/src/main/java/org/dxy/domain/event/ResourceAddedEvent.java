package org.dxy.domain.event;

import lombok.Builder;
import org.dxy.domain.constant.Capability;

import java.util.Set;

/**
 * @description  资源被添加到资源池
 * @param
 * @return
 * @date: 2026/1/18 17:39
 * @auther dxy
 */
@Builder
public record ResourceAddedEvent(
        /**
         * 资源唯一标识
         */
        Long resourceId,

        /**
         * 资源类型，例如机械手、光驱、盘匣等
         */
        String resourceType,

        /**
         * 资源具备的能力集合，用于调度匹配
         * 光驱
         * BURN （刻录光盘）
         * LOAD_DISC （装载光盘）
         * UNLOAD_DISC （弹出光盘）
         */
        Set<Capability> capabilities
) {
}
