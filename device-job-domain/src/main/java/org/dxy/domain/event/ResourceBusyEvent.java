package org.dxy.domain.event;

import lombok.Builder;

/**
 * @ description: 资源占用中，正在执行任务(机械手正在执行抓取或操作)
 * @ author: dxy
 * @ createTime: 2026/1/18 17:12
 */
@Builder
public record ResourceBusyEvent(
        Long resourceId
) implements DomainEvent{

    @Override
    public Long aggregateId() {
        return resourceId;
    }

    @Override
    public String aggregateType() {
        return "";
    }

    @Override
    public String eventType() {
        return "";
    }
}
