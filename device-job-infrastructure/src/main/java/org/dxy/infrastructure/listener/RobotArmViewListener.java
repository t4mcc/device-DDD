package org.dxy.infrastructure.listener;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.RobotStateChangedEvent;
import org.dxy.infrastructure.dao.mapper.RobotArmViewMapper;
import org.dxy.type.po.RobotArmViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 机械手台账读模型投影（RobotArmView）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RobotArmViewListener implements EventListener<RobotStateChangedEvent> {

    private final RobotArmViewMapper mapper;

    @Subscribe
    @Override
    public void on(RobotStateChangedEvent event) {
        upsert(event.robotId().value(), po -> {
            po.setStatus(event.newStatus().name());
            if (event.zPosition() != null) {
                po.setZPosition(event.zPosition());
            }
        });
    }

    @Subscribe
    public void on(DiscPickedEvent event) {
        upsert(event.robotId().value(), po -> {
            po.setCarryingDiscId(event.discId().value());
            po.setStatus("CARRYING");
        });
    }

    @Subscribe
    public void on(DiscPlacedEvent event) {
        upsert(event.robotId().value(), po -> {
            po.setCarryingDiscId(null);
            po.setStatus("IDLE");
        });
    }

    private void upsert(Long robotId, java.util.function.Consumer<RobotArmViewPO> mutator) {
        QueryWrapper<RobotArmViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("robot_id", robotId);
        RobotArmViewPO existing = mapper.selectOne(wrapper);
        RobotArmViewPO po = existing != null ? existing : RobotArmViewPO.builder().robotId(robotId).build();
        mutator.accept(po);
        po.setUpdateTime(LocalDateTime.now());
        if (existing == null) {
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
        log.info("[RobotArmView] 投影更新 | robotId={}, status={}", robotId, po.getStatus());
    }
}
