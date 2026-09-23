package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dxy.type.po.TaskStatusViewPO;

@Mapper
public interface TaskStatusViewMapper extends BaseMapper<TaskStatusViewPO> {
}
