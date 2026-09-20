package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.DiscLocationViewMapper;
import org.dxy.type.po.DiscLocationViewPO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DiscLocationViewService {

    private final DiscLocationViewMapper mapper;

    public void upsert(DiscLocationViewPO po) {
        po.setUpdateTime(LocalDateTime.now());
        LambdaQueryWrapper<DiscLocationViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscLocationViewPO::getDiscId, po.getDiscId());
        DiscLocationViewPO existing = mapper.selectOne(wrapper);
        if (existing == null) {
            mapper.insert(po);
        } else {
            po.setId(existing.getId());
            mapper.updateById(po);
        }
    }

    public DiscLocationViewPO findByDiscId(Long discId) {
        LambdaQueryWrapper<DiscLocationViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscLocationViewPO::getDiscId, discId).last("LIMIT 1");
        return mapper.selectOne(wrapper);
    }

    public List<DiscLocationViewPO> listByDeviceId(Long deviceId) {
        LambdaQueryWrapper<DiscLocationViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscLocationViewPO::getDeviceId, deviceId).orderByDesc(DiscLocationViewPO::getUpdateTime);
        return mapper.selectList(wrapper);
    }

    public List<DiscLocationViewPO> listByDriveId(Long driveId) {
        LambdaQueryWrapper<DiscLocationViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscLocationViewPO::getCurrentDriveId, driveId).orderByDesc(DiscLocationViewPO::getUpdateTime);
        return mapper.selectList(wrapper);
    }

    public List<DiscLocationViewPO> listAll() {
        LambdaQueryWrapper<DiscLocationViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(DiscLocationViewPO::getUpdateTime);
        return mapper.selectList(wrapper);
    }
}
