package org.dxy.cases.port.out;

import org.dxy.domain.model.vo.id.TaskId;

import java.util.Optional;

/** 任务失败详情仓储，不属于 Task 聚合状态。 */
public interface TaskFailureRepository {

    Optional<TaskFailure> getOneByTaskId(TaskId taskId);

    void save(TaskId taskId, String errorCode, String errorReason);

    record TaskFailure(String errorCode, String errorReason) {
    }
}
