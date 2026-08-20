package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BurnCoordinationService {

    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    public BurnResult startBurn(ProcessId processId) {
        log.info("[BurnCoordination] 开始协调 | processId={}", processId.value());

        // 1. 查询可用资源
        List<Disc> availableDiscs = discRepository.findAvailable();
        List<Drive> availableDrives = driveRepository.findAvailable();

        if (availableDiscs.isEmpty() || availableDrives.isEmpty()) {
            log.info("[BurnCoordination] 无可用资源 | processId={}", processId.value());
            return null;
        }

        Disc disc = null;
        Drive drive = null;

        try {
            // 2. 加锁光盘
            for (Disc d : availableDiscs) {
                try {
                    discRepository.lock(d.getDiscId());
                    // 重新加载确认状态
                    disc = discRepository.getById(d.getDiscId());
                    if (disc.getStatus() == org.dxy.type.constant.DiscStatus.AVAILABLE) {
                        break;
                    }
                    disc = null;
                    discRepository.unlock(d.getDiscId());
                } catch (Exception e) {
                    disc = null;
                }
            }

            if (disc == null) {
                log.info("[BurnCoordination] 无可用光盘 | processId={}", processId.value());
                return null;
            }

            // 3. 加锁光驱
            for (Drive d : availableDrives) {
                try {
                    driveRepository.lock(d.getDriveId());
                    // 重新加载确认状态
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
                log.info("[BurnCoordination] 无可用光驱 | processId={}", processId.value());
                discRepository.unlock(disc.getDiscId());
                return null;
            }

            // 4. 领域服务分配（产生事件）
            disc.allocate();
            drive.occupy();

            // 5. 创建 BurnProcess
            BurnProcess process = BurnProcess.start(processId, disc.getDiscId(), drive.getDriveId());

            log.info("[BurnCoordination] 资源分配成功 | processId={}, discId={}, driveId={}",
                    processId.value(), disc.getDiscId().value(), drive.getDriveId().value());

            return new BurnResult(process, disc, drive);

        } catch (Exception e) {
            log.error("[BurnCoordination] 协调异常 | processId={}", processId.value(), e);
            if (disc != null) {
                try { discRepository.unlock(disc.getDiscId()); } catch (Exception ignored) {}
            }
            if (drive != null) {
                try { driveRepository.unlock(drive.getDriveId()); } catch (Exception ignored) {}
            }
            throw e;
        }
    }

    public record BurnResult(BurnProcess process, Disc disc, Drive drive) {}
}
