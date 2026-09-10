package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.infrastructure.dialect.SqlDialectUtil;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskQueryService {

    private final TaskMapper taskMapper;

    public List<TaskPO> listTasks() {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(TaskPO::getCreateTime);
        return taskMapper.selectList(wrapper);
    }

    public List<TaskPO> listTasksByStatus(String status) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getStatus, status)
                .orderByDesc(TaskPO::getCreateTime);
        return taskMapper.selectList(wrapper);
    }

    public List<TaskPO> listTasksByType(String taskType) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getTaskType, taskType)
                .orderByDesc(TaskPO::getCreateTime);
        return taskMapper.selectList(wrapper);
    }

    public TaskPO getTaskById(Long id) {
        return taskMapper.selectById(id);
    }

    /**
     * 查询最新的任务
     * MySQL/PG: SELECT * FROM task ORDER BY create_time DESC LIMIT 1
     * DM: SELECT * FROM task ORDER BY create_time DESC FETCH FIRST 1 ROWS ONLY
     */
    public TaskPO getLatestTask() {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(TaskPO::getCreateTime)
                .last(SqlDialectUtil.limit(1));
        return taskMapper.selectOne(wrapper);
    }
}
