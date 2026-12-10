package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.SetDiscSidesEnabledUseCase;
import org.dxy.domain.command.disc.SetDiscSidesEnabledCommand;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/**
 * 批量启用/禁用盘面：只改禁用标记，不改状态与容量。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SetDiscSidesEnabledUseCaseImpl implements SetDiscSidesEnabledUseCase {

    private final DiscSideRepository discSideRepository;

    @Override
    @Transactional
    public void execute(SetDiscSidesEnabledCommand command) {
        if (command == null || command.sideIds() == null || command.sideIds().isEmpty()) {
            throw new IllegalArgumentException("至少选择一个盘面");
        }
        List<DiscSideId> sideIds = new LinkedHashSet<>(command.sideIds()).stream().toList();
        if (sideIds.stream().anyMatch(id -> id == null || id.value() == null)) {
            throw new IllegalArgumentException("盘面ID不能为空");
        }
        List<DiscSide> sides = discSideRepository.listByIds(sideIds);
        if (sides.size() != sideIds.size()) {
            throw new IllegalArgumentException("存在未登记的盘面");
        }
        for (DiscSide side : sides) {
            if (command.enabled()) {
                side.enable();
            } else {
                side.disable();
            }
        }
        discSideRepository.updateBatch(sides);
        log.info("[批量设置盘面启用状态] sideIds={}, enabled={}",
                sideIds.stream().map(DiscSideId::value).toList(), command.enabled());
    }
}
