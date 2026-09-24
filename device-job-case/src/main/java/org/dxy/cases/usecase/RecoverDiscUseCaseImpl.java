package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RecoverDiscUseCase;
import org.dxy.domain.command.disc.RecoverDiscCommand;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.port.repository.DiscRepository;
import org.springframework.stereotype.Component;

/**
 * 用例实现：人工恢复异常光盘
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecoverDiscUseCaseImpl implements RecoverDiscUseCase {

    private final DiscRepository discRepository;

    @Override
    public void execute(RecoverDiscCommand command) {
        Disc disc = discRepository.getById(command.discId());
        if (disc == null) {
            log.warn("[RecoverDisc] disc not found | discId={}", command.discId().value());
            return;
        }
        disc.recover(command.newLocation(), command.handler());
        discRepository.save(disc);
        log.info("[RecoverDisc] disc recovered | discId={}, handler={}", command.discId().value(), command.handler());
    }
}
