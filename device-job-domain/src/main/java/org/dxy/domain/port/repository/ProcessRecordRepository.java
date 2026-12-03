package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.process.Burn;
import org.dxy.domain.model.aggregate.process.Fetch;
import org.dxy.domain.model.aggregate.process.Flip;
import org.dxy.domain.model.aggregate.process.Move;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.List;

/**
 * 统一流程记录仓储：所有 Burn/Scan/Move/Fetch/Flip 共用一张流程表。
 */
public interface ProcessRecordRepository {

    boolean hasRunning(TaskId taskId);

    boolean existsByTaskId(TaskId taskId, ProcessType processType);

    void save(Burn process);

    void save(Scan process);

    void save(Move process);

    void save(Fetch process);

    void save(Flip process);
}
