package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.TaskId;

/**
 * 统一流程记录仓储：所有流程类型共用一张流程表。
 */
public interface ProcessRepository {

    boolean hasRunning(TaskId taskId);

    boolean existsByTaskId(TaskId taskId, ProcessType processType);

    void save(Process process);
}
