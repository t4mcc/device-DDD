package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.infrastructure.converter.RobotArmConverter;
import org.dxy.infrastructure.dao.mapper.RobotArmMapper;
import org.dxy.type.po.RobotArmPO;
import org.springframework.stereotype.Repository;

/**
 * 仓储实现：机械手聚合
 */
@Repository
@RequiredArgsConstructor
public class RobotArmRepositoryImpl implements RobotArmRepository {

    private final RobotArmMapper robotArmMapper;
    private final RobotArmConverter robotArmConverter;

    @Override
    public RobotArm getById(RobotId robotId) {
        RobotArmPO po = robotArmMapper.selectById(robotId.value());
        if (po == null) {
            RobotArm created = RobotArm.create(robotId);
            robotArmMapper.insert(robotArmConverter.toPO(created));
            return created;
        }
        return robotArmConverter.toDomain(po);
    }

    @Override
    public void save(RobotArm robotArm) {
        RobotArmPO po = robotArmConverter.toPO(robotArm);
        if (robotArmMapper.selectById(po.getId()) == null) {
            robotArmMapper.insert(po);
        } else {
            robotArmMapper.updateById(po);
        }
    }
}
