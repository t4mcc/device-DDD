package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.infrastructure.converter.LogicalDiscConverter;
import org.dxy.infrastructure.dao.mapper.LogicalDiscMapper;
import org.dxy.type.po.LogicalDiscPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓储实现：逻辑盘根状态；文件与文件块由 {@code FileRepository} 维护。
 */
@Repository
@RequiredArgsConstructor
public class LogicalDiscRepositoryImpl implements LogicalDiscRepository {

    private final LogicalDiscMapper logicalDiscMapper;
    private final LogicalDiscConverter logicalDiscConverter;

    @Override
    public Optional<LogicalDisc> findById(LogicalDiscId logicalDiscId) {
        return Optional.ofNullable(logicalDiscConverter.toDomain(
                logicalDiscMapper.selectById(logicalDiscId.value())));
    }

    @Override
    public Optional<LogicalDisc> findByIdForUpdate(LogicalDiscId logicalDiscId) {
        QueryWrapper<LogicalDiscPO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", logicalDiscId.value()).last("limit 1 for update");
        return Optional.ofNullable(logicalDiscConverter.toDomain(
                logicalDiscMapper.selectOne(wrapper)));
    }

    @Override
    public List<LogicalDisc> findOpenForUpdate(StrategyId strategyId) {
        if (strategyId == null) {
            return List.of();
        }
        QueryWrapper<LogicalDiscPO> wrapper = new QueryWrapper<>();
        wrapper.eq("strategy_id", strategyId.value())
                .eq("status", LogicalDiscStatus.OPEN.name())
                .orderByAsc("id")
                .last("for update");
        return logicalDiscMapper.selectList(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .sorted(java.util.Comparator
                        .comparingLong(LogicalDisc::getRemainingBytes).reversed()
                        .thenComparing(disc -> disc.getLogicalDiscId().value()))
                .toList();
    }

    @Override
    public List<LogicalDisc> findByStatus(LogicalDiscStatus status) {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStatus, status.name()).orderByAsc(LogicalDiscPO::getId);
        return logicalDiscMapper.selectList(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public List<LogicalDisc> findByStrategyIdAndStatus(StrategyId strategyId, LogicalDiscStatus status) {
        if (strategyId == null) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStrategyId, strategyId.value())
                .eq(LogicalDiscPO::getStatus, status.name())
                .orderByAsc(LogicalDiscPO::getId);
        return logicalDiscMapper.selectList(wrapper).stream()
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
        return logicalDiscMapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<LogicalDisc> findAll() {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(LogicalDiscPO::getId);
        return logicalDiscMapper.selectList(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public Set<Long> findBoundDiscIds() {
        QueryWrapper<LogicalDiscPO> wrapper = new QueryWrapper<>();
        wrapper.select("disc_id").isNotNull("disc_id");
        return logicalDiscMapper.selectObjs(wrapper).stream()
                .filter(value -> value != null)
                .map(value -> ((Number) value).longValue())
                .collect(Collectors.toSet());
    }

    @Override
    public void save(LogicalDisc logicalDisc) {
        LogicalDiscPO po = logicalDiscConverter.toPO(logicalDisc);
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        LogicalDiscPO existing = logicalDiscMapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(now);
            logicalDiscMapper.insert(po);
        } else {
            logicalDiscMapper.updateById(po);
        }
    }
}
