package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.type.po.DrivePO;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.dao.service.DriveService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl implements DriveRepository {

    private final DriveService driveService;
    private final RedissonClient redissonClient;

    @Override
    public Drive getById(DriveId driveId) {
        DrivePO po = driveService.getById(driveId.value());
        if (po == null) return null;
        return toDomain(po);
    }

    @Override
    public Drive findIdleDrive() {
        List<DrivePO> idleDrives = driveService.findIdleDrives();
        if (idleDrives.isEmpty()) return null;
        return toDomain(idleDrives.get(0));
    }

    @Override
    public Drive findAndLockIdleDrive(Consumer<Drive> allocateAction) {
        List<DrivePO> idleDrives = driveService.findIdleDrives();
        for (DrivePO po : idleDrives) {
            Long driveId = po.getId();
            RLock lock = redissonClient.getLock("drive-lock:" + driveId);
            boolean locked = false;
            try {
                locked = lock.tryLock(100, 5000, TimeUnit.MILLISECONDS);
                if (!locked) continue;
                Drive drive = toDomain(po);
                if (!drive.isIdle()) continue;
                allocateAction.accept(drive);
                this.update(drive);
                return drive;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                if (locked && lock.isHeldByCurrentThread()) lock.unlock();
            }
        }
        throw new IllegalStateException("没有可用光驱");
    }

    @Override
    public void update(Drive drive) {
        DrivePO po = DrivePO.builder()
                .id(drive.getDriveId().value())
                .status(drive.isIdle() ? "IDLE" : "BUSY")
                .build();
        driveService.updateById(po);
    }

    private Drive toDomain(DrivePO po) {
        return new Drive(DriveId.of(po.getId()), null);
    }
}
