package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.vo.AcquiredResources;
import org.dxy.domain.port.repository.BurnResourceRepository;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.DriveConverter;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
@Repository
@RequiredArgsConstructor
public class BurnResourceRepositoryImpl implements BurnResourceRepository {

    private final DiscService discService;
    private final DriveService driveService;
    private final DiscConverter discConverter;
    private final DriveConverter driveConverter;
    private final RedissonClient redissonClient;

    /**
     * 原子获取「一个可用光盘 + 一个空闲光驱」。
     *
     * <p>策略：先对候选光盘加 Redis 锁，再对候选光驱加 Redis 锁，
     * 两个锁都拿到后，锁内复核状态并做数据库条件更新（CAS），
     * 任一环节失败则释放已获取的锁并继续尝试下一个组合；
     * 全部失败返回 empty。整个过程中「获取」阶段要么都拿到，要么都不拿。</p>
     */
    @Override
    public Optional<AcquiredResources> acquireResources() {
        List<DiscPO> available = discService.findAvailableDiscIds();
        List<DrivePO> idle = driveService.findIdleDrives();
        if (available.isEmpty() || idle.isEmpty()) {
            return Optional.empty();
        }

        for (DiscPO discPO : available) {
            RLock discLock = redissonClient.getLock("disc-lock:" + discPO.getId());
            boolean discLocked = false;
            try {
                discLocked = discLock.tryLock(100, 5000, TimeUnit.MILLISECONDS);
                if (!discLocked) {
                    continue;
                }

                Disc disc = loadDisc(discPO.getId());
                if (disc == null || disc.getStatus() != DiscStatus.AVAILABLE) {
                    continue;
                }

                for (DrivePO drivePO : idle) {
                    RLock driveLock = redissonClient.getLock("drive-lock:" + drivePO.getId());
                    boolean driveLocked = false;
                    try {
                        driveLocked = driveLock.tryLock(100, 5000, TimeUnit.MILLISECONDS);
                        if (!driveLocked) {
                            continue;
                        }

                        Drive drive = loadDrive(drivePO.getId());
                        if (drive == null || !drive.isIdle()) {
                            continue;
                        }

                        // 双 CAS 条件更新：只有状态仍可用时才能占用
                        boolean discClaimed = discService.claimIf(
                                disc.getDiscId().value(), DiscStatus.AVAILABLE.name(), DiscStatus.ALLOCATED.name());
                        boolean driveClaimed = driveService.claimIf(
                                drive.getDriveId().value(), DriveStatus.IDLE.name(), DriveStatus.BUSY.name());

                        if (discClaimed && driveClaimed) {
                            disc.allocate();
                            drive.occupy();
                            log.info("[Resource] 原子获取成功 | discId={}, driveId={}",
                                    disc.getDiscId().value(), drive.getDriveId().value());
                            return Optional.of(new AcquiredResources(disc, drive));
                        }

                        // CAS 失败：释放已占用的一个，继续尝试
                        if (discClaimed) {
                            discService.claimIf(
                                    disc.getDiscId().value(), DiscStatus.ALLOCATED.name(), DiscStatus.AVAILABLE.name());
                        }
                        if (driveClaimed) {
                            driveService.claimIf(
                                    drive.getDriveId().value(), DriveStatus.BUSY.name(), DriveStatus.IDLE.name());
                        }

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        if (driveLocked && driveLock.isHeldByCurrentThread()) {
                            driveLock.unlock();
                        }
                    }
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                if (discLocked && discLock.isHeldByCurrentThread()) {
                    discLock.unlock();
                }
            }
        }
        return Optional.empty();
    }

    private Disc loadDisc(Long id) {
        DiscPO po = discService.getById(id);
        return po == null ? null : discConverter.toDomain(po);
    }

    private Drive loadDrive(Long id) {
        DrivePO po = driveService.getById(id);
        return po == null ? null : driveConverter.toDomain(po);
    }
}
