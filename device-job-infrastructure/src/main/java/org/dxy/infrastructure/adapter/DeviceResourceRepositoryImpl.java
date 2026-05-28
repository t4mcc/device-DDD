package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.application.port.DeviceResourceRepository;
import org.dxy.infrastructure.dao.mapper.ResourceMapper;
import org.dxy.type.po.ResourcePO;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DeviceResourceRepositoryImpl implements DeviceResourceRepository {

    private final ResourceMapper resourceMapper;

    @Override
    public UpsertResult upsertByDeviceTypeAndCode(ResourcePO resource) {
        ResourcePO existing = resourceMapper.selectOne(new LambdaQueryWrapper<ResourcePO>()
                .eq(ResourcePO::getDeviceCode, resource.getDeviceCode())
                .eq(ResourcePO::getResourceType, resource.getResourceType())
                .eq(ResourcePO::getResourceCode, resource.getResourceCode())
                .last("LIMIT 1"));

        if (existing == null) {
            resourceMapper.insert(resource);
            return new UpsertResult(true, resource.getId());
        }

        existing.setDeviceId(resource.getDeviceId());
        existing.setStatus(resource.getStatus());
        existing.setMetadataJson(resource.getMetadataJson());
        resourceMapper.updateById(existing);
        return new UpsertResult(false, existing.getId());
    }
}
