package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Service;

@Service
public class TaskServiceImpl extends ServiceImpl<TaskMapper, TaskPO> implements TaskService {
}