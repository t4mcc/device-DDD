package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.RobotAggregate;
import org.dxy.domain.port.repository.RobotRepository;
import org.springframework.stereotype.Repository;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/12 22:39
 */

@Slf4j
@Repository
@RequiredArgsConstructor
public class RobotRepositoryImpl implements RobotRepository {

    @Override
    public RobotAggregate acquireAvailableRobot() {
        return null;
    }
}
