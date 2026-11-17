package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.infrastructure.converter.LogicalDiscConverter;
import org.dxy.infrastructure.dao.service.LogicalDiscService;
import org.dxy.type.po.LogicalDiscPO;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓储实现：逻辑盘根状态；文件与文件块由 {@code FileRepository} 维护。
 */
@Repository
@RequiredArgsConstructor
public class LogicalDiscRepositoryImpl
        extends AbstractRepository<LogicalDisc, LogicalDiscId, LogicalDiscPO, LogicalDiscService>
        implements LogicalDiscRepository {

    private final LogicalDiscService logicalDiscService;
    private final LogicalDiscConverter logicalDiscConverter;

    @Override
    protected LogicalDiscService service() { return logicalDiscService; }

    @Override
    protected LogicalDiscPO toPO(LogicalDisc logicalDisc) { return logicalDiscConverter.toPO(logicalDisc); }

    @Override
    protected LogicalDisc toDomain(LogicalDiscPO po) { return logicalDiscConverter.toDomain(po); }

    @Override
    protected Long toDatabaseId(LogicalDiscId logicalDiscId) { return logicalDiscId.value(); }

    @Override
    public LogicalDisc getById(LogicalDiscId logicalDiscId) {
        if (logicalDiscId == null) {
            return null;
        }
        return logicalDiscConverter.toDomain(logicalDiscService.getById(logicalDiscId.value()));
    }

    @Override
    public List<LogicalDisc> listByStatus(LogicalDiscStatus status) {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStatus, status.name()).orderByAsc(LogicalDiscPO::getId);
        return logicalDiscService.list(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public List<LogicalDisc> listByStrategyIdAndStatus(StrategyId strategyId, LogicalDiscStatus status) {
        if (strategyId == null) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStrategyId, strategyId.value())
                .eq(LogicalDiscPO::getStatus, status.name())
                .orderByAsc(LogicalDiscPO::getId);
        return logicalDiscService.list(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public boolean existsByStrategyId(StrategyId strategyId) {
        if (strategyId == null) {
            return false;
        }
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStrategyId, strategyId.value());
        return logicalDiscService.count(wrapper) > 0;
    }

    @Override
    public List<LogicalDisc> list() {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(LogicalDiscPO::getId);
        return logicalDiscService.list(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public Set<Long> listBoundDiscIds() {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(LogicalDiscPO::getDiscId).isNotNull(LogicalDiscPO::getDiscId);
        return logicalDiscService.listObjs(wrapper).stream()
                .filter(value -> value != null)
                .map(value -> ((Number) value).longValue())
                .collect(Collectors.toSet());
    }

    @Override
    public List<LogicalDisc> listByIds(Collection<LogicalDiscId> logicalDiscIds) {
        if (logicalDiscIds.isEmpty()) {
            return List.of();
        }
        return logicalDiscService.listByIds(logicalDiscIds.stream().map(LogicalDiscId::value).toList()).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(LogicalDiscId logicalDiscId) {
        return logicalDiscId != null && logicalDiscService.getById(logicalDiscId.value()) != null;
    }

    @Override
    public long count() {
        return logicalDiscService.count();
    }

}
