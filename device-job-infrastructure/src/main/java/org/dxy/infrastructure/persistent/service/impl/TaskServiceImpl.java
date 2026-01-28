package org.dxy.infrastructure.persistent.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.api.po.TaskPO;
import org.dxy.infrastructure.persistent.mapper.TaskMapper;
import org.dxy.infrastructure.persistent.service.TaskService;
import org.springframework.stereotype.Service;

/**
 * @description 任务服务实现
 * @author dxy
 * @createTime 2026/1/28 23:03
 */
@Service
public class TaskServiceImpl extends ServiceImpl<TaskMapper, TaskPO> implements TaskService {
}