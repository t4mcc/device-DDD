package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dxy.type.po.AlarmPO;

@Mapper
public interface AlarmMapper extends BaseMapper<AlarmPO> {
}
