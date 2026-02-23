package org.dxy.infrastructure.persistent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.api.po.TaskPO;
import org.dxy.domain.constant.TaskStatus;
import org.dxy.infrastructure.persistent.mapper.TaskMapper;
import org.dxy.infrastructure.persistent.service.TaskService;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * @description 任务服务实现
 * @author dxy
 * @createTime 2026/1/28 23:03
 */
@Service
public class TaskServiceImpl extends ServiceImpl<TaskMapper, TaskPO> implements TaskService {
    @Override
    public Map<String, Long> countByStatus() {
        Map<String, Long> result = new HashMap<>();

        for (TaskStatus status : TaskStatus.values()) {
            LambdaQueryWrapper<TaskPO> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(TaskPO::getStatus, status.name());
            long count = this.count(queryWrapper);
            result.put(status.name(), count);
        }

        return result;
    }

    @Override
    public void clearAll() {
        this.remove(new LambdaQueryWrapper<>());
    }
}