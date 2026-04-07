package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Robot;

public interface RobotRepository {
    Robot acquireAvailableRobot();
}
