package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.AcquiredResources;
import org.dxy.domain.model.vo.id.BurnId;
import org.dxy.domain.port.repository.BurnResourceRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BurnCoordinationService {

    private final BurnResourceRepository burnResourceRepository;

    /**
     * 启动烧录：原子地获得「一个可用光盘 + 一个空闲光驱」，绑定到 Burn。
     *
     * <p>资源获取是单个原子操作（{@link BurnResourceRepository#acquireResources()}），
     * 要么同时成功，要么同时失败，领域服务不做任何补偿。</p>
     */
    public BurnResult startBurn(BurnId burnId) {
        log.info("[BurnCoordination] 开始协调 | burnId={}", burnId.value());

        AcquiredResources resources = burnResourceRepository.acquireResources()
                .orElseThrow(NoAvailableResourceException::new);

        Disc disc = resources.disc();
        Drive drive = resources.drive();

        Burn process = Burn.allocateResources(burnId, disc.getDiscId(), drive.getDriveId());

        log.info("[BurnCoordination] 资源分配成功 | burnId={}, discId={}, driveId={}",
                burnId.value(), disc.getDiscId().value(), drive.getDriveId().value());

        return new BurnResult(process, disc, drive);
    }

    public record BurnResult(Burn process, Disc disc, Drive drive) {}

    public static class NoAvailableResourceException extends RuntimeException {
        public NoAvailableResourceException() {
            super("no available disc or drive");
        }
    }
}
