package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.TransportJob;
import org.dxy.domain.model.vo.id.JobId;
import org.dxy.domain.port.repository.TransportJobRepository;
import org.dxy.infrastructure.converter.TransportJobConverter;
import org.dxy.infrastructure.dao.mapper.TransportJobMapper;
import org.dxy.type.po.TransportJobPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class TransportJobRepositoryImpl implements TransportJobRepository {

    private final TransportJobMapper transportJobMapper;
    private final TransportJobConverter transportJobConverter;

    @Override
    public TransportJob getById(JobId jobId) {
        TransportJobPO po = transportJobMapper.selectById(jobId.value());
        if (po == null) return null;
        return transportJobConverter.toDomain(po);
    }

    @Override
    public void save(TransportJob transportJob) {
        TransportJobPO po = transportJobConverter.toPO(transportJob);
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        transportJobMapper.insert(po);
    }

    @Override
    public void update(TransportJob transportJob) {
        TransportJobPO po = transportJobConverter.toPO(transportJob);
        po.setUpdateTime(LocalDateTime.now());
        transportJobMapper.updateById(po);
    }
}
