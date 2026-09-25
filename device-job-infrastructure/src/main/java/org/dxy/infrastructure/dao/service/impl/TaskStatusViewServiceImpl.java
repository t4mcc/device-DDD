package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.TaskStatusViewMapper;
import org.dxy.infrastructure.dao.service.TaskStatusViewService;
import org.dxy.type.po.TaskStatusViewPO;
import org.springframework.stereotype.Service;

@Service
public class TaskStatusViewServiceImpl extends ServiceImpl<TaskStatusViewMapper, TaskStatusViewPO> implements TaskStatusViewService {
}