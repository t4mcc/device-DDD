package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.converter.DriveMapper;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.po.DrivePO;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DriveRepositoryImpl implements DriveRepository {

    private final DriveService driveService;
    private final DriveMapper driveMapper;
    private final RedissonClient redissonClient;

    @Override
    public Drive getById(DriveId driveId) {
        DrivePO po = driveService.getById(driveId.value());
        if (po == null) return null;
        return driveMapper.toDomain(po);
    }

    @Override
    public List<Drive> findAvailable() {
        List<DrivePO> idleDrives = driveService.findIdleDrives();
        return idleDrives.stream()
                .map(driveMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void lock(DriveId driveId) {
        RLock lock = redissonClient.getLock("drive-lock:" + driveId.value());
        try {
            boolean locked = lock.tryLock(100, 5000, TimeUnit.MILLISECONDS);
            if (!locked) {
                throw new RuntimeException("Failed to acquire lock for drive: " + driveId.value());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while locking drive: " + driveId.value(), e);
        }
    }

    @Override
    public void unlock(DriveId driveId) {
        RLock lock = redissonClient.getLock("drive-lock:" + driveId.value());
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    @Override
    public void update(Drive drive) {
        DrivePO po = driveMapper.toPO(drive);
        driveService.updateById(po);
    }
}
