package org.dxy.infrastructure.persistent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.dxy.api.po.ResourcePO;

/**
 * @description 资源Mapper
 * @author dxy
 * @createTime 2026/1/28 22:54
 */
@Mapper
public interface ResourceMapper extends BaseMapper<ResourcePO> {
}
