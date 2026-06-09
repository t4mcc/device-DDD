package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Robot;
import org.dxy.domain.model.vo.id.RobotId;

public interface RobotRepository {
    Robot findAvailable();
    Robot findById(RobotId robotId);
    void update(Robot robot);
}
