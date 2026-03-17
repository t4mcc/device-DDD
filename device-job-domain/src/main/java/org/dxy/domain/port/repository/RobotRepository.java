package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.RobotAggregate;

public interface RobotRepository {
    RobotAggregate acquireAvailableRobot();
}
