package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dxy.type.po.TaskPO;

/**
 * @description 任务Mapper
 * @author dxy
 * @createTime 2026/1/28 23:01
 */
@Mapper
public interface TaskMapper extends BaseMapper<TaskPO> {
}