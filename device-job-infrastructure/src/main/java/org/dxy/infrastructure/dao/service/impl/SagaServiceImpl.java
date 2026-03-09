package org.dxy.infrastructure.dao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.api.po.SagaPO;
import org.dxy.type.constant.BurnSagaStep;
import org.dxy.type.constant.SagaStatus;
import org.dxy.type.constant.SagaType;
import org.dxy.infrastructure.dao.mapper.SagaMapper;
import org.dxy.infrastructure.dao.service.SagaService;
import org.springframework.stereotype.Service;

/**
 * @ description: Saga服务实现
 * @ author: dxy
 * @ createTime: 2026/2/27
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SagaServiceImpl extends ServiceImpl<SagaMapper, SagaPO> implements SagaService {


    @Override
    public SagaPO findSagaByTaskId(Long taskId) {
        LambdaQueryWrapper<SagaPO> wrapper = new LambdaQueryWrapper<SagaPO>()
                .eq(SagaPO::getTaskId,taskId);
        return getOne(wrapper);
    }



    @Override
    public SagaPO initBurnSaga(Long sagaId, Long taskId) {
        return SagaPO.builder()
                .id(sagaId)
                .taskId(taskId)
                .type(SagaType.BURN_TASK.getCode())
                .build();
    }
}