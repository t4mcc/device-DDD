package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveDomainService {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    public ResourceAllocation allocate(TaskId taskId) {
        log.info("开始分配资源, taskId={}", taskId);

        Disc disc = discRepository.findAndLockBlankDisc(
                d -> d.allocateToTask(taskId));

        if (disc == null) {
            log.info("无可用光盘, taskId={}", taskId);
            return null;
        }

        Drive drive = driveRepository.findAndLockIdleDrive(
                d -> d.allocateToTask(taskId));

        if (drive == null) {
            log.info("无可用光驱, taskId={}", taskId);
            disc.release();
            discRepository.update(disc);
            return null;
        }

        log.info("资源分配成功, taskId={}, discId={}, driveId={}",
                taskId, disc.getDiscId(), drive.getDriveId());

        return new ResourceAllocation(disc.getDiscId(), drive.getDriveId());
    }
}