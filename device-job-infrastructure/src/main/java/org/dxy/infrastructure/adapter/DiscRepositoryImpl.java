package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.type.po.DiscPO;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.infrastructure.converter.DiscMapper;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.type.constant.DiscStatus;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
@Repository
@RequiredArgsConstructor
public class DiscRepositoryImpl implements DiscRepository {
    private final DiscService discService;
    private final RedissonClient redissonClient;
    private final DiscMapper discMapper;

    @Override
    public Disc getById(DiscId discId) {
        DiscPO po = discService.getById(discId.value());
        if (po == null) return null;
        return discMapper.toDomain(po);
    }

    @Override
    public Disc findBlankDisc() {
        List<DiscPO> availableDiscs = discService.findAvailableDiscIds();
        if (availableDiscs.isEmpty()) return null;
        return discMapper.toDomain(availableDiscs.get(0));
    }

    @Override
    public Disc findAndLockBlankDisc(Consumer<Disc> allocateAction) {
        List<DiscPO> blankDiscs = discService.findAvailableDiscIds();

        for (DiscPO po : blankDiscs) {
            Long discId = po.getId();
            RLock lock = redissonClient.getLock("disc-lock:" + discId);

            boolean locked = false;
            try {
                locked = lock.tryLock(100, 5000, TimeUnit.MILLISECONDS);
                if (!locked) continue;

                Disc disc = discMapper.toDomain(po);

                if (disc.getStatus() != DiscStatus.AVAILABLE) continue;

                // ⚡ 回调业务逻辑，聚合状态变化在这里发生
                allocateAction.accept(disc);

                this.update(disc);
                return disc;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                if (locked && lock.isHeldByCurrentThread()) lock.unlock();
            }
        }

        throw new IllegalStateException("没有可用光盘");
    }

    @Override
    public void update(Disc disc) {
        DiscPO po = discMapper.toPO(disc);
        discService.updateById(po);
    }


}
