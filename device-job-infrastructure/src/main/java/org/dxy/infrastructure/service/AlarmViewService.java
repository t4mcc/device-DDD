package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.AlarmViewMapper;
import org.dxy.type.po.AlarmViewPO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlarmViewService {

    private final AlarmViewMapper mapper;

    public void insert(AlarmViewPO po) {
        po.setRaisedTime(LocalDateTime.now());
        if (po.getAcknowledged() == null) {
            po.setAcknowledged(false);
        }
        mapper.insert(po);
    }

    public void acknowledge(Long id) {
        AlarmViewPO po = new AlarmViewPO();
        po.setId(id);
        po.setAcknowledged(true);
        mapper.updateById(po);
    }

    public List<AlarmViewPO> listByTaskId(Long taskId) {
        LambdaQueryWrapper<AlarmViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlarmViewPO::getTaskId, taskId).orderByDesc(AlarmViewPO::getRaisedTime);
        return mapper.selectList(wrapper);
    }

    public List<AlarmViewPO> listByAlarmType(String alarmType) {
        LambdaQueryWrapper<AlarmViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlarmViewPO::getAlarmType, alarmType).orderByDesc(AlarmViewPO::getRaisedTime);
        return mapper.selectList(wrapper);
    }

    public List<AlarmViewPO> listUnacknowledged() {
        LambdaQueryWrapper<AlarmViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlarmViewPO::getAcknowledged, false).orderByDesc(AlarmViewPO::getRaisedTime);
        return mapper.selectList(wrapper);
    }

    public List<AlarmViewPO> listAll() {
        LambdaQueryWrapper<AlarmViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(AlarmViewPO::getRaisedTime);
        return mapper.selectList(wrapper);
    }
}
