package org.dxy.infrastructure.adapter;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.out.ResourceCountPort;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

/**
 * 资源数量 Redis 实现。
 *
 * <p>用 Redisson 原子计数器维护可用光盘 / 空闲光驱数量，
 * 启动时从数据库当前状态初始化。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResourceCountRedisAdapter implements ResourceCountPort {

    private static final String DISC_AVAILABLE_KEY = "res:count:disc:available";
    private static final String DRIVE_IDLE_KEY = "res:count:drive:idle";

    private final DiscService discService;
    private final DriveService driveService;
    private final RedissonClient redissonClient;

    @PostConstruct
    public void init() {
        long availableDiscs = discService.findAvailableDiscIds().size();
        long idleDrives = driveService.findIdleDrives().size();
        redissonClient.getAtomicLong(DISC_AVAILABLE_KEY).set(availableDiscs);
        redissonClient.getAtomicLong(DRIVE_IDLE_KEY).set(idleDrives);
        log.info("[ResourceCount] 初始化计数 | 可用光盘={}, 空闲光驱={}", availableDiscs, idleDrives);
    }

    @Override
    public void incrementAvailableDisc() {
        RAtomicLong counter = redissonClient.getAtomicLong(DISC_AVAILABLE_KEY);
        log.info("[ResourceCount] 可用光盘 +1 → {}", counter.incrementAndGet());
    }

    @Override
    public void decrementAvailableDisc() {
        RAtomicLong counter = redissonClient.getAtomicLong(DISC_AVAILABLE_KEY);
        log.info("[ResourceCount] 可用光盘 -1 → {}", counter.decrementAndGet());
    }

    @Override
    public void incrementIdleDrive() {
        RAtomicLong counter = redissonClient.getAtomicLong(DRIVE_IDLE_KEY);
        log.info("[ResourceCount] 空闲光驱 +1 → {}", counter.incrementAndGet());
    }

    @Override
    public void decrementIdleDrive() {
        RAtomicLong counter = redissonClient.getAtomicLong(DRIVE_IDLE_KEY);
        log.info("[ResourceCount] 空闲光驱 -1 → {}", counter.decrementAndGet());
    }
}
