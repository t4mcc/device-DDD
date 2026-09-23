package org.dxy.domain.model.policy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 自发现策略：在设备内扫描空白光盘 + 空闲光驱。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceDiscoveryPolicy {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    public void discover(Task task) {
        List<Disc> availableDiscs = discRepository.findAvailable();
        List<Drive> idleDrives = driveRepository.findIdle();
        if (availableDiscs.isEmpty() || idleDrives.isEmpty()) {
            throw new IllegalStateException("没有可用的空白光盘或空闲光驱");
        }
        Disc disc = availableDiscs.get(0);
        Drive drive = idleDrives.get(0);
        task.foundDiscAndDrive(disc.getDiscId(), drive.getDriveId());
    }
}
