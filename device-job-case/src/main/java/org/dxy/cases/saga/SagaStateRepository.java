package org.dxy.cases.saga;

import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;

/**
 * Saga 状态仓储端口（应用层定义，基础设施实现）。
 */
public interface SagaStateRepository {

    void save(SagaState state);

    SagaState load(TaskId taskId);

    void delete(TaskId taskId);

    /** 进程重启后待恢复的 RUNNING 状态。 */
    List<SagaState> findRunning();
}
