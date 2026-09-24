package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.constant.RobotStatus;
import org.dxy.type.po.RobotArmPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：RobotArm 聚合 ↔ RobotArmPO
 */
@Component
public class RobotArmConverter {

    public RobotArmPO toPO(RobotArm robot) {
        return RobotArmPO.builder()
                .id(robot.getRobotId().value())
                .status(robot.getStatus() != null ? robot.getStatus().name() : null)
                .carryingDiscId(robot.getCarryingDiscId() != null ? robot.getCarryingDiscId().value() : null)
                .zPosition(robot.getZPosition())
                .build();
    }

    public RobotArm toDomain(RobotArmPO po) {
        if (po == null) {
            return null;
        }
        return RobotArm.load(
                RobotId.builder().value(po.getId()).build(),
                po.getStatus() != null ? RobotStatus.valueOf(po.getStatus()) : RobotStatus.IDLE,
                po.getCarryingDiscId() != null ? DiscId.builder().value(po.getCarryingDiscId()).build() : null,
                po.getZPosition()
        );
    }
}
