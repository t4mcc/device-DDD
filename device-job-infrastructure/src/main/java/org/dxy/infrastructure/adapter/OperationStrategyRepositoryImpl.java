package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.OperationStrategy;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.OperationStrategyRepository;
import org.dxy.infrastructure.converter.OperationStrategyConverter;
import org.dxy.infrastructure.dao.service.OperationStrategyService;
import org.dxy.infrastructure.dao.service.StrategyMagazineBindingService;
import org.dxy.type.po.OperationStrategyPO;
import org.dxy.type.po.StrategyMagazineBindingPO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 仓储实现：作业策略。
 */
@Repository
@RequiredArgsConstructor
public class OperationStrategyRepositoryImpl
        extends AbstractRepository<OperationStrategy, StrategyId, OperationStrategyPO, OperationStrategyService>
        implements OperationStrategyRepository {

    private final OperationStrategyService service;
    private final StrategyMagazineBindingService bindingService;
    private final OperationStrategyConverter converter;

    @Override
    protected OperationStrategyService service() { return service; }

    @Override
    protected OperationStrategyPO toPO(OperationStrategy strategy) { return converter.toPO(strategy); }

    @Override
    protected OperationStrategy toDomain(OperationStrategyPO po) {
        return converter.toDomain(po, loadMagazineIds(po.getId()));
    }

    @Override
    protected Long toDatabaseId(StrategyId strategyId) { return strategyId.value(); }

    @Override
    public OperationStrategy getById(StrategyId strategyId) {
        if (strategyId == null) {
            return null;
        }
        OperationStrategyPO po = service.getById(strategyId.value());
        return po == null ? null : toDomain(po);
    }

    @Override
    public Optional<OperationStrategy> getOneByBucketId(BucketId bucketId) {
        if (bucketId == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getBucketId, bucketId.value());
        OperationStrategyPO po = service.getOne(wrapper);
        return po == null ? Optional.empty() : Optional.of(toDomain(po));
    }

    @Override
    public boolean existsByBucketId(BucketId bucketId) {
        if (bucketId == null) {
            return false;
        }
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getBucketId, bucketId.value());
        return service.count(wrapper) > 0;
    }

    @Override
    public List<OperationStrategy> list() {
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(OperationStrategyPO::getDeviceId);
        return service.list(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public long count() {
        return service.count();
    }

    @Override
    @Transactional
    public boolean removeWithBindings(StrategyId strategyId) {
        if (strategyId == null) {
            return false;
        }
        bindingService.removePhysicallyByStrategyIds(List.of(strategyId.value()));
        return service.removeById(strategyId.value());
    }

    @Override
    @Transactional
    public boolean removeBatchWithBindings(Collection<StrategyId> strategyIds) {
        if (strategyIds.isEmpty()) {
            return true;
        }
        List<Long> ids = strategyIds.stream().map(StrategyId::value).toList();
        bindingService.removePhysicallyByStrategyIds(ids);
        return service.removeByIds(ids);
    }

    @Override
    public List<OperationStrategy> listDueBurn(LocalDateTime now) {
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getBurnMode, BurnMode.SCHEDULED.name())
                .isNotNull(OperationStrategyPO::getBurnNextRunAt)
                .le(OperationStrategyPO::getBurnNextRunAt, now)
                .orderByAsc(OperationStrategyPO::getBurnNextRunAt);
        return service.list(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    public List<OperationStrategy> listDueClean(LocalDateTime now) {
        LambdaQueryWrapper<OperationStrategyPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OperationStrategyPO::getCleanMode, CleanMode.SCHEDULED.name())
                .isNotNull(OperationStrategyPO::getCleanNextRunAt)
                .le(OperationStrategyPO::getCleanNextRunAt, now)
                .orderByAsc(OperationStrategyPO::getCleanNextRunAt);
        return service.list(wrapper).stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional
    public boolean saveWithBindings(OperationStrategy strategy) {
        if (!service.saveOrUpdate(converter.toPO(strategy))) {
            return false;
        }
        replaceMagazineBindings(strategy);
        return true;
    }

    @Override
    public List<OperationStrategy> listByIds(Collection<StrategyId> strategyIds) {
        if (strategyIds.isEmpty()) {
            return List.of();
        }
        return service.listByIds(strategyIds.stream().map(StrategyId::value).toList()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(StrategyId strategyId) {
        return strategyId != null && service.getById(strategyId.value()) != null;
    }

    private Set<MagazineId> loadMagazineIds(Long strategyId) {
        LambdaQueryWrapper<StrategyMagazineBindingPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StrategyMagazineBindingPO::getStrategyId, strategyId);
        Set<MagazineId> ids = new LinkedHashSet<>();
        for (StrategyMagazineBindingPO binding : bindingService.list(wrapper)) {
            ids.add(MagazineId.builder().value(binding.getMagazineId()).build());
        }
        return ids;
    }

    private void replaceMagazineBindings(OperationStrategy strategy) {
        bindingService.removePhysicallyByStrategyIds(List.of(strategy.getStrategyId().value()));
        for (MagazineId magazineId : strategy.getMagazineIds()) {
            bindingService.save(StrategyMagazineBindingPO.builder()
                    .strategyId(strategy.getStrategyId().value())
                    .magazineId(magazineId.value())
                    .build());
        }
    }

    @Override
    public void updateNextRuns(StrategyId strategyId, LocalDateTime burnNextRunAt, LocalDateTime cleanNextRunAt) {
        service.updateById(OperationStrategyPO.builder()
                .id(strategyId.value())
                .burnNextRunAt(burnNextRunAt)
                .cleanNextRunAt(cleanNextRunAt)
                .build());
    }

    @Override
    public void markBurnRun(StrategyId strategyId, LocalDateTime nextRunAt) {
        service.updateById(OperationStrategyPO.builder()
                .id(strategyId.value())
                .burnNextRunAt(nextRunAt)
                .build());
    }

    @Override
    public void markCleanRun(StrategyId strategyId, LocalDateTime nextRunAt) {
        service.updateById(OperationStrategyPO.builder()
                .id(strategyId.value())
                .cleanNextRunAt(nextRunAt)
                .build());
    }
}
