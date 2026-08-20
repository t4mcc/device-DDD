package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.ResourceAllocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiscMoveDomainService {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    public ResourceAllocation allocate(TaskId taskId, TaskType taskType) {
        log.info("开始分配资源, taskId={}, type={}", taskId, taskType);

        // 1. 查询可用资源
        List<Disc> availableDiscs = discRepository.findAvailable();
        List<Drive> availableDrives = driveRepository.findAvailable();

        if (availableDiscs.isEmpty() || availableDrives.isEmpty()) {
            log.info("无可用资源, taskId={}", taskId);
            return null;
        }

        Disc disc = null;
        Drive drive = null;

        try {
            // 2. 加锁光盘
            for (Disc d : availableDiscs) {
                try {
                    discRepository.lock(d.getDiscId());
                    disc = discRepository.getById(d.getDiscId());
                    if (disc.getStatus() == DiscStatus.AVAILABLE) {
                        break;
                    }
                    disc = null;
                    discRepository.unlock(d.getDiscId());
                } catch (Exception e) {
                    disc = null;
                }
            }

            if (disc == null) {
                log.info("无可用光盘, taskId={}", taskId);
                return null;
            }

            // 3. 加锁光驱
            for (Drive d : availableDrives) {
                try {
                    driveRepository.lock(d.getDriveId());
                    drive = driveRepository.getById(d.getDriveId());
                    if (drive.isIdle()) {
                        break;
                    }
                    drive = null;
                    driveRepository.unlock(d.getDriveId());
                } catch (Exception e) {
                    drive = null;
                }
            }

            if (drive == null) {
                log.info("无可用光驱, taskId={}", taskId);
                discRepository.unlock(disc.getDiscId());
                return null;
            }

            // 4. 分配（产生事件）
            disc.allocate();
            drive.occupy();

            log.info("资源分配成功, taskId={}, discId={}, driveId={}",
                    taskId, disc.getDiscId(), drive.getDriveId());

            return new ResourceAllocation(disc.getDiscId(), drive.getDriveId());

        } catch (Exception e) {
            log.error("分配异常, taskId={}", taskId, e);
            if (disc != null) {
                try { discRepository.unlock(disc.getDiscId()); } catch (Exception ignored) {}
            }
            if (drive != null) {
                try { driveRepository.unlock(drive.getDriveId()); } catch (Exception ignored) {}
            }
            throw e;
        }
    }
}
