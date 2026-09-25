package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.dxy.infrastructure.dao.mapper.DriveLedgerViewMapper;
import org.dxy.infrastructure.dao.service.DriveLedgerViewService;
import org.dxy.type.po.DriveLedgerViewPO;
import org.springframework.stereotype.Service;

@Service
public class DriveLedgerViewServiceImpl extends ServiceImpl<DriveLedgerViewMapper, DriveLedgerViewPO> implements DriveLedgerViewService {
}