package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dxy.type.po.SagaPO;

/**
 * @ description: Saga数据访问层
 * @ author: dxy
 * @ createTime: 2026/2/27
 */
@Mapper
public interface SagaMapper extends BaseMapper<SagaPO> {
}