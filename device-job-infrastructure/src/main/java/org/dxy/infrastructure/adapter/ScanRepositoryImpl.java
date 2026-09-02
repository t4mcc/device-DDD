package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.id.ScanId;
import org.dxy.domain.port.repository.ScanRepository;
import org.dxy.infrastructure.converter.ScanConverter;
import org.dxy.infrastructure.dao.mapper.ScanMapper;
import org.dxy.type.po.ScanPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class ScanRepositoryImpl implements ScanRepository {

    private final ScanMapper scanMapper;
    private final ScanConverter scanConverter;

    @Override
    public Scan getById(ScanId scanId) {
        ScanPO po = scanMapper.selectById(scanId.value());
        if (po == null) return null;
        return scanConverter.toDomain(po);
    }

    @Override
    public void save(Scan scan) {
        ScanPO po = scanConverter.toPO(scan);
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        scanMapper.insert(po);
    }

    @Override
    public void update(Scan scan) {
        ScanPO po = scanConverter.toPO(scan);
        po.setUpdateTime(LocalDateTime.now());
        scanMapper.updateById(po);
    }
}
