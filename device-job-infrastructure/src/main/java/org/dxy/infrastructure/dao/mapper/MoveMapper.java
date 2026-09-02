package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dxy.type.po.MovePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MoveMapper extends BaseMapper<MovePO> {
}
