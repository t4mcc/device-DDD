package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.infrastructure.converter.OperationStrategyConverter;
import org.dxy.infrastructure.dao.mapper.OperationStrategyMapper;
import org.dxy.infrastructure.dao.mapper.StrategyMagazineBindingMapper;
import org.dxy.type.po.OperationStrategyPO;
import org.dxy.type.po.StrategyMagazineBindingPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 仓储实现：作业策略。
 */
@Repository
@RequiredArgsConstructor
public class OperationStrategyRepositoryImpl implements OperationStrategyRepository {

    private final OperationStrategyMapper mapper;
    private final StrategyMagazineBindingMapper bindingMapper;
    private final OperationStrategyConverter converter;

    @Override
    public OperationStrategy getById(StrategyId strategyId) {
        if (strategyId == null) {
            return null;
        }
        OperationStrategyPO po = mapper.selectById(strategyId.value());
        return po == null ? null : toDomain(po);
    }

    @Override
    public Optional<OperationStrategy> getByIdForUpdate(StrategyId strategyId) {
        if (strategyId == null) {
            return Optional.empty();
        }
        QueryWrapper<OperationStrategyPO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", strategyId.value()).last("limit 1 for update");
        OperationStrategyPO po = mapper.selectOne(wrapper);
        return po == null ? Optional.empty() : Optional.of(toDomain(po));
    }

    @Override
    public Optional<OperationStrategy> getOneByBucketId(BucketId bucketId) {
        if (bucketId == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getBucketId, bucketId.value()).last("limit 1");
        OperationStrategyPO po = mapper.selectOne(wrapper);
        return po == null ? Optional.empty() : Optional.of(toDomain(po));
    }

    @Override
    public boolean existsByBucketId(BucketId bucketId) {
        if (bucketId == null) {
            return false;
        }
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getBucketId, bucketId.value());
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<OperationStrategy> list() {
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(OperationStrategyPO::getDeviceId);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public List<OperationStrategy> listDueBurn(LocalDateTime now) {
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getBurnMode, BurnMode.SCHEDULED.name())
                .isNotNull(OperationStrategyPO::getBurnNextRunAt)
                .le(OperationStrategyPO::getBurnNextRunAt, now)
                .orderByAsc(OperationStrategyPO::getBurnNextRunAt);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public List<OperationStrategy> listDueClean(LocalDateTime now) {
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getCleanMode, CleanMode.SCHEDULED.name())
                .isNotNull(OperationStrategyPO::getCleanNextRunAt)
                .le(OperationStrategyPO::getCleanNextRunAt, now)
                .orderByAsc(OperationStrategyPO::getCleanNextRunAt);
        return mapper.selectList(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public void save(OperationStrategy strategy) {
        OperationStrategyPO po = converter.toPO(strategy);
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        OperationStrategyPO existing = mapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(po.getCreateTime() != null ? po.getCreateTime() : now);
            mapper.insert(po);
        } else {
            po.setCreateTime(existing.getCreateTime());
            // 调度状态由专用方法维护，普通保存不得覆盖
            po.setBurnNextRunAt(existing.getBurnNextRunAt());
            po.setCleanNextRunAt(existing.getCleanNextRunAt());
            mapper.updateById(po);
        }
        replaceMagazineBindings(strategy);
    }

    private OperationStrategy toDomain(OperationStrategyPO po) {
        return converter.toDomain(po, loadMagazineIds(po.getId()));
    }

    private Set<MagazineId> loadMagazineIds(Long strategyId) {
        LambdaQueryWrapper<StrategyMagazineBindingPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StrategyMagazineBindingPO::getStrategyId, strategyId);
        Set<MagazineId> ids = new LinkedHashSet<>();
        for (StrategyMagazineBindingPO binding : bindingMapper.selectList(wrapper)) {
            ids.add(MagazineId.builder().value(binding.getMagazineId()).build());
        }
        return ids;
    }

    private void replaceMagazineBindings(OperationStrategy strategy) {
        LambdaQueryWrapper<StrategyMagazineBindingPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StrategyMagazineBindingPO::getStrategyId, strategy.getStrategyId().value());
        bindingMapper.delete(wrapper);
        for (MagazineId magazineId : strategy.getMagazineIds()) {
            bindingMapper.insert(StrategyMagazineBindingPO.builder()
                    .strategyId(strategy.getStrategyId().value())
                    .magazineId(magazineId.value())
                    .build());
        }
    }

    @Override
    public void updateNextRuns(StrategyId strategyId, LocalDateTime burnNextRunAt, LocalDateTime cleanNextRunAt) {
        OperationStrategyPO po = mapper.selectById(strategyId.value());
        if (po == null) {
            return;
        }
        po.setBurnNextRunAt(burnNextRunAt);
        po.setCleanNextRunAt(cleanNextRunAt);
        po.setUpdateTime(LocalDateTime.now());
        mapper.updateById(po);
    }

    @Override
    public void markBurnRun(StrategyId strategyId, LocalDateTime nextRunAt) {
        OperationStrategyPO po = mapper.selectById(strategyId.value());
        if (po == null) {
            return;
        }
        po.setBurnNextRunAt(nextRunAt);
        po.setUpdateTime(LocalDateTime.now());
        mapper.updateById(po);
    }

    @Override
    public void markCleanRun(StrategyId strategyId, LocalDateTime nextRunAt) {
        OperationStrategyPO po = mapper.selectById(strategyId.value());
        if (po == null) {
            return;
        }
        po.setCleanNextRunAt(nextRunAt);
        po.setUpdateTime(LocalDateTime.now());
        mapper.updateById(po);
    }
}
