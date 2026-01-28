package org.dxy.infrastructure.persistent.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.api.po.ResourcePO;
import org.dxy.infrastructure.persistent.mapper.ResourceMapper;
import org.dxy.infrastructure.persistent.service.ResourceService;
import org.springframework.stereotype.Service;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/28 22:57
 */
@Service
public class ResourceServiceImpl extends ServiceImpl<ResourceMapper, ResourcePO> implements ResourceService {

}
