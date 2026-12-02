package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.process.ProcessRecord;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;
import java.util.Optional;

/**
 * 统一流程记录仓储：所有 Burn/Scan/Move/Fetch/Flip 共用一张流程表。
 */
public interface ProcessRecordRepository {

    Optional<ProcessRecord> find(ProcessType processType, Long processId);

    List<ProcessRecord> findByTaskId(TaskId taskId);

    void save(ProcessRecord processRecord);
}
