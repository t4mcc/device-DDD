package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ConfirmDiscMediaUseCase;
import org.dxy.domain.command.disc.ConfirmDiscMediaCommand;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/** 批量人工确认光盘介质信息。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfirmDiscMediaUseCaseImpl implements ConfirmDiscMediaUseCase {

    private final DiscRepository discRepository;

    @Override
    @Transactional
    public void execute(ConfirmDiscMediaCommand command) {
        if (command == null || command.discIds() == null || command.discIds().isEmpty()) {
            throw new IllegalArgumentException("至少选择一张光盘");
        }
        List<DiscId> discIds = new LinkedHashSet<>(command.discIds()).stream().toList();
        if (discIds.stream().anyMatch(id -> id == null || id.value() == null)) {
            throw new IllegalArgumentException("光盘ID不能为空");
        }
        List<Disc> discs = discRepository.listByIds(discIds);
        if (discs.size() != discIds.size()) {
            throw new IllegalArgumentException("存在未登记的光盘");
        }
        discs.forEach(disc -> disc.confirmMedia(command.model(), command.status()));
        discRepository.updateBatch(discs);
        log.info("[批量确认光盘介质] discIds={}, model={}, status={}",
                discIds.stream().map(DiscId::value).toList(), command.model(), command.status());
    }
}
