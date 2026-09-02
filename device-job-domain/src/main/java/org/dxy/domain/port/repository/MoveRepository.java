package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Move;
import org.dxy.domain.model.vo.id.MoveId;

public interface MoveRepository {

    Move getById(MoveId moveId);

    void save(Move move);

    void update(Move move);
}
