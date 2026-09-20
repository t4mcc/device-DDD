package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.TaskStatusViewMapper;
import org.dxy.type.po.TaskStatusViewPO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskStatusViewService {

    private final TaskStatusViewMapper mapper;

    public void insert(TaskStatusViewPO po) {
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        mapper.insert(po);
    }

    public void updateByTaskId(TaskStatusViewPO po) {
        po.setUpdateTime(LocalDateTime.now());
        LambdaQueryWrapper<TaskStatusViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskStatusViewPO::getTaskId, po.getTaskId());
        mapper.update(po, wrapper);
    }

    public TaskStatusViewPO findByTaskId(Long taskId) {
        LambdaQueryWrapper<TaskStatusViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskStatusViewPO::getTaskId, taskId).last("LIMIT 1");
        return mapper.selectOne(wrapper);
    }

    public List<TaskStatusViewPO> listByStatus(String status) {
        LambdaQueryWrapper<TaskStatusViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskStatusViewPO::getStatus, status).orderByDesc(TaskStatusViewPO::getUpdateTime);
        return mapper.selectList(wrapper);
    }

    public List<TaskStatusViewPO> listByTaskType(String taskType) {
        LambdaQueryWrapper<TaskStatusViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskStatusViewPO::getTaskType, taskType).orderByDesc(TaskStatusViewPO::getUpdateTime);
        return mapper.selectList(wrapper);
    }

    public List<TaskStatusViewPO> listAll() {
        LambdaQueryWrapper<TaskStatusViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(TaskStatusViewPO::getUpdateTime);
        return mapper.selectList(wrapper);
    }
}
