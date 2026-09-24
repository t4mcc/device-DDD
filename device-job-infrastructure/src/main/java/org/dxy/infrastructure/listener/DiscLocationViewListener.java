package org.dxy.infrastructure.listener;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.disc.DiscLocationUpdatedEvent;
import org.dxy.domain.event.disc.DiscRecoveredEvent;
import org.dxy.domain.event.robot.DiscDropAbnormalEvent;
import org.dxy.domain.event.robot.DiscMoveStartedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.event.robot.DiscReturnedEvent;
import org.dxy.infrastructure.dao.mapper.DiscLocationViewMapper;
import org.dxy.type.constant.LocationType;
import org.dxy.type.po.DiscLocationViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 光盘台账读模型投影（DiscLocationView）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DiscLocationViewListener implements EventListener<DiscPickedEvent> {

    private final DiscLocationViewMapper mapper;

    @Subscribe
    @Override
    public void on(DiscPickedEvent event) {
        upsert(event.discId().value(), po -> {
            po.setStatus("CARRIED");
            if (event.sourceLocation() != null) {
                po.setCurrentLocation(event.sourceLocation().positionKey());
            }
            po.setCurrentDriveId(null);
        });
    }

    @Subscribe
    public void on(DiscMoveStartedEvent event) {
        upsert(event.discId().value(), po -> po.setStatus("CARRIED"));
    }

    @Subscribe
    public void on(DiscMovedEvent event) {
        upsert(event.discId().value(), po -> po.setStatus("CARRIED"));
    }

    @Subscribe
    public void on(DiscPlacedEvent event) {
        upsert(event.discId().value(), po -> {
            if (event.targetType() == LocationType.DRIVE) {
                po.setStatus("IN_DRIVE");
                po.setCurrentDriveId(event.targetRef());
                po.setCurrentLocation("DRIVE:" + event.targetRef());
            } else {
                po.setStatus("IN_LIBRARY");
                po.setCurrentDriveId(null);
                po.setCurrentLocation("SLOT:" + event.targetRef());
            }
        });
    }

    @Subscribe
    public void on(DiscReturnedEvent event) {
        upsert(event.discId().value(), po -> {
            po.setStatus("IN_LIBRARY");
            po.setCurrentDriveId(null);
            if (event.homeLocation() != null) {
                po.setCurrentLocation(event.homeLocation().positionKey());
            }
        });
    }

    @Subscribe
    public void on(DiscLocationUpdatedEvent event) {
        upsert(event.discId().value(), po -> {
            po.setStatus(event.status() != null ? event.status().name() : null);
            if (event.location() != null) {
                po.setCurrentLocation(event.location().positionKey());
            }
            po.setCurrentDriveId(event.currentDriveId() != null ? event.currentDriveId().value() : null);
        });
    }

    @Subscribe
    public void on(DiscRecoveredEvent event) {
        upsert(event.discId().value(), po -> {
            po.setStatus("IN_LIBRARY");
            po.setCurrentDriveId(null);
            if (event.location() != null) {
                po.setCurrentLocation(event.location().positionKey());
            }
        });
    }

    @Subscribe
    public void on(DiscDropAbnormalEvent event) {
        upsert(event.discId().value(), po -> po.setStatus("ABNORMAL"));
    }

    private void upsert(Long discId, java.util.function.Consumer<DiscLocationViewPO> mutator) {
        QueryWrapper<DiscLocationViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("disc_id", discId);
        DiscLocationViewPO existing = mapper.selectOne(wrapper);
        DiscLocationViewPO po = existing != null ? existing : DiscLocationViewPO.builder().discId(discId).build();
        mutator.accept(po);
        po.setUpdateTime(LocalDateTime.now());
        if (existing == null) {
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
        log.info("[DiscLocationView] 投影更新 | discId={}, status={}, location={}", discId, po.getStatus(), po.getCurrentLocation());
    }
}
