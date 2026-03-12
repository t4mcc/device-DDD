package org.dxy.domain.port;

import org.dxy.domain.model.aggregate.RobotAggregate;

public interface RobotRepository {
    RobotAggregate acquireAvailableRobot();
}
