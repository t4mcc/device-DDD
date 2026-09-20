package org.dxy.domain.model.strategy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.type.constant.DiscStatus;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExplicitResourcePolicy {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    public AllocationResult allocate(Task task, DiscId discId, DriveId driveId) {
        if (discId != null) {
            Disc disc = discRepository.getById(discId);
            if (disc == null) {
                return AllocationResult.failure("DISC_NOT_FOUND", "光盘不存在: " + discId);
            }
            if (disc.getStatus() != DiscStatus.AVAILABLE) {
                return AllocationResult.failure("DISC_NOT_AVAILABLE", "光盘不可用: " + discId);
            }
        }

        if (driveId != null) {
            Drive drive = driveRepository.getById(driveId);
            if (drive == null) {
                return AllocationResult.failure("DRIVE_NOT_FOUND", "光驱不存在: " + driveId);
            }
            if (!drive.isIdle()) {
                return AllocationResult.failure("DRIVE_NOT_IDLE", "光驱不空闲: " + driveId);
            }
        }

        if (discId == null) {
            return AllocationResult.failure("DISC_NOT_SPECIFIED", "未指定光盘");
        }
        if (driveId == null) {
            return AllocationResult.failure("DRIVE_NOT_SPECIFIED", "未指定光驱");
        }

        return AllocationResult.success(discId, driveId);
    }
}
