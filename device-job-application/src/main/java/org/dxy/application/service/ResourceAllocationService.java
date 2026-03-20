package org.dxy.application.service;

import lombok.RequiredArgsConstructor;
import org.dxy.application.port.ResourceLockService;
import org.dxy.domain.model.entity.Disc;
import org.dxy.domain.model.entity.Drive;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.type.constant.AllocationFailReason;
import org.dxy.type.dto.AllocationResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/20 22:36
 */
@Service
@RequiredArgsConstructor
public class ResourceAllocationService {
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final ResourceLockService resourceLockService;


    public AllocationResult allocate() {
        // 1️⃣ 先找光盘（一般不涉及竞争）
        Disc disc = discRepository.findAvailableDisc();
        if (disc == null) {
            return AllocationResult.fail(AllocationFailReason.NO_DISC);
        }

        // 2️⃣ 找光驱（可能需要多次尝试）
        List<Drive> drives = driveRepository.findIdleDrives();

        for (Drive drive : drives) {

            boolean locked = resourceLockService.tryLockDrive(drive.getDriveId().getValue());

            if (!locked) {
                continue; // 被抢了，试下一个
            }

            // ✅ 成功锁定
            return AllocationResult.success(
                    disc.getDiscId().getValue(),
                    drive.getDriveId().getValue()
            );
        }

        // 3️⃣ 没抢到光驱
        return AllocationResult.fail(AllocationFailReason.DRIVE_LOCKED);
    }

}
