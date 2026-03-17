package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.SlotAggregate;
import org.dxy.domain.model.vo.id.SlotId;
import org.dxy.domain.port.repository.SlotRepository;
import org.springframework.stereotype.Repository;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 22:40
 */

@Slf4j
@Repository
@RequiredArgsConstructor
public class SlotRepositoryImpl implements SlotRepository {

    @Override
    public SlotAggregate getById(SlotId slotId) {
        return null;
    }
}
