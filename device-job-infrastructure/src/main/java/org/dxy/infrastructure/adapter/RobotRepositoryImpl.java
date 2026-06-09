package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Robot;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.port.repository.RobotRepository;
import org.dxy.infrastructure.dao.mapper.RobotMapper;
import org.dxy.type.constant.RobotStatus;
import org.dxy.type.po.RobotPO;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class RobotRepositoryImpl implements RobotRepository {

    private final RobotMapper robotMapper;

    @Override
    public Robot findAvailable() {
        RobotPO po = robotMapper.selectOne(
                new LambdaQueryWrapper<RobotPO>()
                        .eq(RobotPO::getStatus, RobotStatus.IDLE.name())
                        .last("LIMIT 1"));
        return po == null ? null : toDomain(po);
    }

    @Override
    public Robot findById(RobotId robotId) {
        RobotPO po = robotMapper.selectById(robotId.value());
        return po == null ? null : toDomain(po);
    }

    @Override
    public void update(Robot robot) {
        robotMapper.updateById(toPO(robot));
    }

    private RobotPO toPO(Robot robot) {
        return RobotPO.builder()
                .id(robot.getRobotId().value())
                .status(robot.getStatus().name())
                .build();
    }

    private Robot toDomain(RobotPO po) {
        return new Robot(
                RobotId.of(po.getId()),
                RobotStatus.valueOf(po.getStatus())
        );
    }
}
