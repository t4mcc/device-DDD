package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.RecoverDiscUseCase;
import org.dxy.domain.command.disc.RecoverDiscCommand;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.springframework.stereotype.Component;

/**
 * 用例实现：人工恢复异常光盘
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecoverDiscUseCaseImpl implements RecoverDiscUseCase {

    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;

    @Override
    public void execute(RecoverDiscCommand command) {
        Disc disc = discRepository.getById(command.discId());
        if (disc == null) {
            log.warn("[RecoverDisc] disc not found | discId={}", command.discId().value());
            return;
        }
        DeviceId deviceId = disc.getDeviceId() != null
                ? DeviceId.builder().value(disc.getDeviceId()).build() : null;
        disc.recover(toLocation(deviceId, command.newLocation()), command.handler());
        discRepository.save(disc);
        log.info("[RecoverDisc] disc recovered | discId={}, handler={}", command.discId().value(), command.handler());
    }

    /** 把人工指定的坐标解析为类型化位置（盘匣由坐标定位）。 */
    private DiscLocation toLocation(DeviceId deviceId, DiscPosition position) {
        if (position == null || deviceId == null) {
            return new DiscLocation.Unknown();
        }
        Magazine magazine = magazineRepository.findByCoordinate(
                deviceId, position.column(), position.layer(), position.magazineSlot());
        if (magazine == null) {
            return new DiscLocation.Unknown();
        }
        return new DiscLocation.InMagazineSlot(magazine.getMagazineId(), position.discSlot());
    }
}
