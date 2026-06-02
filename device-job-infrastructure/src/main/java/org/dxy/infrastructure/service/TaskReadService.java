package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.TaskReadMapper;
import org.dxy.type.po.TaskReadPO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskReadService {

    private final TaskReadMapper taskReadMapper;

    public void save(TaskReadPO po) {
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        taskReadMapper.insert(po);
    }

    public void update(TaskReadPO po) {
        po.setUpdateTime(LocalDateTime.now());
        taskReadMapper.updateById(po);
    }

    public TaskReadPO findById(Long id) {
        return taskReadMapper.selectById(id);
    }

    public List<TaskReadPO> findByGroupId(Long groupId) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getTaskGroupId, groupId)
                .orderByAsc(TaskReadPO::getSortOrder);
        return taskReadMapper.selectList(wrapper);
    }

    public List<TaskReadPO> findByParentId(Long parentId) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getParentId, parentId)
                .orderByAsc(TaskReadPO::getSortOrder);
        return taskReadMapper.selectList(wrapper);
    }

    public TaskReadPO findByGroupIdAndStepCode(Long groupId, String stepCode) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getTaskGroupId, groupId)
                .eq(TaskReadPO::getStepCode, stepCode)
                .last("limit 1");
        return taskReadMapper.selectOne(wrapper);
    }

    public List<TaskReadPO> listAll() {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(TaskReadPO::getCreateTime);
        return taskReadMapper.selectList(wrapper);
    }

    public List<TaskReadPO> listByStatus(String status) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getStatus, status)
                .orderByDesc(TaskReadPO::getCreateTime);
        return taskReadMapper.selectList(wrapper);
    }

    public List<TaskReadPO> listByType(String taskType) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getTaskType, taskType)
                .orderByDesc(TaskReadPO::getCreateTime);
        return taskReadMapper.selectList(wrapper);
    }

    public List<TaskReadPO> listRootNodes() {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getLevel, 1)
                .orderByDesc(TaskReadPO::getCreateTime);
        return taskReadMapper.selectList(wrapper);
    }

    public List<TaskReadPO> listRootNodesByStatus(String status) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getLevel, 1)
                .eq(TaskReadPO::getStatus, status)
                .orderByDesc(TaskReadPO::getCreateTime);
        return taskReadMapper.selectList(wrapper);
    }

    public List<TaskReadPO> listRootNodesByType(String taskType) {
        LambdaQueryWrapper<TaskReadPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskReadPO::getLevel, 1)
                .eq(TaskReadPO::getTaskType, taskType)
                .orderByDesc(TaskReadPO::getCreateTime);
        return taskReadMapper.selectList(wrapper);
    }
}
