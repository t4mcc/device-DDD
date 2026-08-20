package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.BurnProcessRepository;
import org.dxy.type.po.BurnProcessPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class BurnProcessRepositoryImpl implements BurnProcessRepository {

    private final org.dxy.infrastructure.dao.mapper.BurnProcessMapper burnProcessMapper;
    private final org.dxy.infrastructure.converter.BurnProcessMapper converter;

    @Override
    public BurnProcess getById(ProcessId processId) {
        BurnProcessPO po = burnProcessMapper.selectById(processId.value());
        if (po == null) return null;
        return converter.toDomain(po);
    }

    @Override
    public BurnProcess findByDiscId(DiscId discId) {
        LambdaQueryWrapper<BurnProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BurnProcessPO::getDiscId, discId.value()).last("limit 1");
        BurnProcessPO po = burnProcessMapper.selectOne(wrapper);
        if (po == null) return null;
        return converter.toDomain(po);
    }

    @Override
    public void save(BurnProcess process) {
        BurnProcessPO po = converter.toPO(process);
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        burnProcessMapper.insert(po);
    }

    @Override
    public void update(BurnProcess process) {
        BurnProcessPO po = converter.toPO(process);
        po.setUpdateTime(LocalDateTime.now());
        burnProcessMapper.updateById(po);
    }
}
