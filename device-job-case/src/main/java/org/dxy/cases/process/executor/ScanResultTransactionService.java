package org.dxy.cases.process.executor;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.disc.DiscSideProvisioner;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.vo.DiscScanResult;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.springframework.stereotype.Component;

/**
 * 扫描结果事务服务：把型号与盘面状态落到物理光盘和当前朝上盘面。
 */
@Component
@RequiredArgsConstructor
public class ScanResultTransactionService {

    private final DiscRepository discRepository;
    private final DiscSideRepository discSideRepository;
    private final DiscSideProvisioner discSideProvisioner;

    public void apply(Disc disc, DiscScanResult result) {
        if (disc == null || result == null || !result.success()) {
            return;
        }
        if (result.model() != null) {
            disc.confirmSpec(result.model());
            discRepository.save(disc);
        }
        discSideProvisioner.ensureSides(disc);
        DiscSide side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
        if (side != null && result.sideStatus() != null) {
            side.applyScanStatus(result.sideStatus());
            discSideRepository.save(side);
        }
    }
}
