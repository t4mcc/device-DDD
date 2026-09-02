package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Move;
import org.dxy.domain.model.vo.id.MoveId;
import org.dxy.domain.port.repository.MoveRepository;
import org.dxy.infrastructure.converter.MoveConverter;
import org.dxy.infrastructure.dao.mapper.MoveMapper;
import org.dxy.type.po.MovePO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
@RequiredArgsConstructor
public class MoveRepositoryImpl implements MoveRepository {

    private final MoveMapper moveMapper;
    private final MoveConverter moveConverter;

    @Override
    public Move getById(MoveId moveId) {
        MovePO po = moveMapper.selectById(moveId.value());
        if (po == null) return null;
        return moveConverter.toDomain(po);
    }

    @Override
    public void save(Move move) {
        MovePO po = moveConverter.toPO(move);
        po.setCreateTime(LocalDateTime.now());
        po.setUpdateTime(LocalDateTime.now());
        moveMapper.insert(po);
    }

    @Override
    public void update(Move move) {
        MovePO po = moveConverter.toPO(move);
        po.setUpdateTime(LocalDateTime.now());
        moveMapper.updateById(po);
    }
}
