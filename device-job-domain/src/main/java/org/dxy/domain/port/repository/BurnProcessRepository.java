package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.BurnProcess;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.ProcessId;

public interface BurnProcessRepository {

    BurnProcess getById(ProcessId processId);

    BurnProcess findByDiscId(DiscId discId);

    void save(BurnProcess process);

    void update(BurnProcess process);
}
