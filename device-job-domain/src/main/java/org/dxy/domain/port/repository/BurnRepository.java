package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Burn;
import org.dxy.domain.model.vo.id.BurnId;

public interface BurnRepository {

    Burn getById(BurnId burnId);

    void save(Burn burn);

    void update(Burn burn);
}
