package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.infrastructure.converter.DiscMapper;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.po.DiscPO;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl implements DiscRepository {

    private final DiscService discService;
    private final DiscMapper discMapper;
    private final RedissonClient redissonClient;

    @Override
    public Disc getById(DiscId discId) {
        DiscPO po = discService.getById(discId.value());
        if (po == null) return null;
        return discMapper.toDomain(po);
    }

    @Override
    public List<Disc> findAvailable() {
        List<DiscPO> availableDiscs = discService.findAvailableDiscIds();
        return availableDiscs.stream()
                .map(discMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void lock(DiscId discId) {
        RLock lock = redissonClient.getLock("disc-lock:" + discId.value());
        try {
            boolean locked = lock.tryLock(100, 5000, TimeUnit.MILLISECONDS);
            if (!locked) {
                throw new RuntimeException("Failed to acquire lock for disc: " + discId.value());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while locking disc: " + discId.value(), e);
        }
    }

    @Override
    public void unlock(DiscId discId) {
        RLock lock = redissonClient.getLock("disc-lock:" + discId.value());
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
        }
    }

    @Override
    public void update(Disc disc) {
        DiscPO po = discMapper.toPO(disc);
        discService.updateById(po);
    }
}
