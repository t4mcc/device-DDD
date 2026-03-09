package org.dxy.infrastructure.dao.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.api.po.SagaPO;

public interface SagaService extends IService<SagaPO> {

    /**
     * 根据光盘ID查找刻录Saga状态
     */
    SagaPO findSagaByTaskId(Long taskId);


    SagaPO initBurnSaga(Long sagaId, Long taskId);
}