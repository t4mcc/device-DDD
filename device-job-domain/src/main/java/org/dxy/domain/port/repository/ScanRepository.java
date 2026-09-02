package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Scan;
import org.dxy.domain.model.vo.id.ScanId;

public interface ScanRepository {

    Scan getById(ScanId scanId);

    void save(Scan scan);

    void update(Scan scan);
}
