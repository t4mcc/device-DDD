package org.dxy.infrastructure.listener;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.drive.DriveForceReleasedEvent;
import org.dxy.domain.event.drive.DriveLoadedEvent;
import org.dxy.domain.event.drive.DriveReleasedEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.DriveStatusChangedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.infrastructure.dao.mapper.DriveLedgerViewMapper;
import org.dxy.type.constant.LocationType;
import org.dxy.type.po.DriveLedgerViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 光驱台账读模型投影（DriveLedgerView）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DriveLedgerViewListener implements EventListener<DriveReservedEvent> {

    private final DriveLedgerViewMapper mapper;

    @Subscribe
    @Override
    public void on(DriveReservedEvent event) {
        upsert(event.driveId().value(), po -> {
            po.setDeviceId(event.deviceId());
            po.setStatus("BUSY");
        });
    }

    @Subscribe
    public void on(DriveStatusChangedEvent event) {
        upsert(event.driveId().value(), po -> {
            po.setDeviceId(event.deviceId());
            po.setStatus(event.newStatus().name());
        });
    }

    @Subscribe
    public void on(DriveLoadedEvent event) {
        upsert(event.driveId().value(), po -> {
            po.setCurrentDiscId(event.discId().value());
            po.setStatus("BUSY");
        });
    }

    @Subscribe
    public void on(DriveReleasedEvent event) {
        upsert(event.driveId().value(), po -> {
            po.setCurrentDiscId(null);
            po.setStatus("IDLE");
        });
    }

    @Subscribe
    public void on(DriveForceReleasedEvent event) {
        upsert(event.driveId().value(), po -> {
            po.setCurrentDiscId(null);
            po.setStatus("IDLE");
        });
    }

    @Subscribe
    public void on(TrayEjectedEvent event) {
        upsert(event.driveId().value(), po -> po.setTrayState("EJECTED"));
    }

    @Subscribe
    public void on(TrayRetractedEvent event) {
        upsert(event.driveId().value(), po -> po.setTrayState("RETRACTED"));
    }

    @Subscribe
    public void on(DiscPlacedEvent event) {
        if (event.targetType() != LocationType.DRIVE) {
            return;
        }
        upsert(event.targetRef(), po -> po.setCurrentDiscId(event.discId().value()));
    }

    @Subscribe
    public void on(DiscPickedEvent event) {
        QueryWrapper<DriveLedgerViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("current_disc_id", event.discId().value());
        DriveLedgerViewPO po = mapper.selectOne(wrapper);
        if (po != null) {
            po.setCurrentDiscId(null);
            po.setUpdateTime(LocalDateTime.now());
            mapper.updateById(po);
        }
    }

    private void upsert(Long driveId, java.util.function.Consumer<DriveLedgerViewPO> mutator) {
        QueryWrapper<DriveLedgerViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("drive_id", driveId);
        DriveLedgerViewPO existing = mapper.selectOne(wrapper);
        DriveLedgerViewPO po = existing != null ? existing : DriveLedgerViewPO.builder().driveId(driveId).build();
        mutator.accept(po);
        po.setUpdateTime(LocalDateTime.now());
        if (existing == null) {
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
        log.info("[DriveLedgerView] 投影更新 | driveId={}, status={}", driveId, po.getStatus());
    }
}
