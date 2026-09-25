package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.MagazineMapper;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Service;

@Service
public class MagazineServiceImpl extends ServiceImpl<MagazineMapper, MagazinePO> implements MagazineService {
}
