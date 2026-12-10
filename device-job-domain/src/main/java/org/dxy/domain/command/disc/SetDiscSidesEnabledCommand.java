package org.dxy.domain.command.disc;

import lombok.Builder;
import org.dxy.domain.command.Command;
import org.dxy.domain.model.vo.id.DiscSideId;

import java.util.List;

/**
 * 批量启用/禁用盘面。
 *
 * @param sideIds 盘面标识
 * @param enabled true 启用；false 禁用
 */
@Builder
public record SetDiscSidesEnabledCommand(
        List<DiscSideId> sideIds,
        boolean enabled
) implements Command {
}
