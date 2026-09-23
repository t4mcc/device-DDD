package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.id.RobotId;

public interface RobotArmRepository {

    RobotArm getById(RobotId robotId);

    void save(RobotArm robotArm);
}
