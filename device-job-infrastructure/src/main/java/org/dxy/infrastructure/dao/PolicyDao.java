package org.dxy.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dxy.type.po.PolicyPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PolicyDao extends BaseMapper<PolicyPO> {
}
