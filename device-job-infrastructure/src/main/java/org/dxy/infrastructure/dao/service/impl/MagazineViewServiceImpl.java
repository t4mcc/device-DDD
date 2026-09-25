package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.MagazineViewMapper;
import org.dxy.infrastructure.dao.service.MagazineViewService;
import org.dxy.type.po.MagazineViewPO;
import org.springframework.stereotype.Service;

@Service
public class MagazineViewServiceImpl extends ServiceImpl<MagazineViewMapper, MagazineViewPO> implements MagazineViewService {
}