package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.BucketMapper;
import org.dxy.infrastructure.dao.service.BucketService;
import org.dxy.type.po.BucketPO;
import org.springframework.stereotype.Service;

@Service
public class BucketServiceImpl extends ServiceImpl<BucketMapper, BucketPO> implements BucketService {
}
