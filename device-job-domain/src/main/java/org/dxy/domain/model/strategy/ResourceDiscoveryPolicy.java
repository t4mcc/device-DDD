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
import org.dxy.type.constant.DriveStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceDiscoveryPolicy {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    public AllocationResult discover(Task task) {
        List<Disc> availableDiscs = discRepository.findAvailable();
        if (availableDiscs.isEmpty()) {
            return AllocationResult.failure("NO_AVAILABLE_DISC", "没有可用的空白光盘");
        }

        List<Drive> idleDrives = driveRepository.findIdle();
        if (idleDrives.isEmpty()) {
            return AllocationResult.failure("NO_IDLE_DRIVE", "没有空闲的光驱");
        }

        Disc disc = availableDiscs.get(0);
        Drive drive = idleDrives.get(0);

        return AllocationResult.success(disc.getDiscId(), drive.getDriveId());
    }
}
