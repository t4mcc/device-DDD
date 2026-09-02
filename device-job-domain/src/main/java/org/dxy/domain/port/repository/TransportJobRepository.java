package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.TransportJob;
import org.dxy.domain.model.vo.id.JobId;

public interface TransportJobRepository {

    TransportJob getById(JobId jobId);

    void save(TransportJob transportJob);

    void update(TransportJob transportJob);
}
