package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DrumViewMapper;
import org.dxy.infrastructure.dao.service.DrumViewService;
import org.dxy.type.po.DrumViewPO;
import org.springframework.stereotype.Service;

@Service
public class DrumViewServiceImpl extends ServiceImpl<DrumViewMapper, DrumViewPO> implements DrumViewService {
}