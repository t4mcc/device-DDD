package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BurnService {

//    private final DriveRepository driveRepository;
//    private final DiscRepository discRepository;

    public boolean burnDisc(DiscId discId, DriveId driveId) {
//        Disc disc = discRepository.findById(discId);
//        Drive drive = driveRepository.findById(driveId);
//
//        // 聚合验证
//        disc.validateCanBurn(disc.getCapacity());
//
//        // 执行硬件刻录（基础设施实现）
//        performBurn(disc, drive);
//
//        // 聚合状态更新
//        disc.markBurned();
//        discRepository.save(disc);
        return true;
    }

//    private void performBurn(Disc disc, Drive drive) {
//        // 调用底层 API 或硬件驱动
//        // 这里可以是 JNI / 串口 / 网络协议等
//    }
}
