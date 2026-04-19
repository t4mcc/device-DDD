package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dxy.type.po.ResourcePO;

/**
 * @description 资源Mapper
 * @author dxy
 * @createTime 2026/1/28 22:54
 */
@Mapper
public interface ResourceMapper extends BaseMapper<ResourcePO> {
}
