package org.dxy.infrastructure.listener;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.infrastructure.dao.mapper.DrumViewMapper;
import org.dxy.type.po.DrumViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 转筒台账读模型投影：记录当前对准机械手的列。
 * <p>转筒是 Device 内部机构，但读模型独立于聚合，供监控系统查看。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DrumViewListener implements EventListener<DrumRotatedEvent> {

    private final DrumViewMapper mapper;

    @Subscribe
    @Override
    public void on(DrumRotatedEvent event) {
        QueryWrapper<DrumViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("device_id", event.deviceId().value());
        DrumViewPO existing = mapper.selectOne(wrapper);
        DrumViewPO po = existing != null ? existing : DrumViewPO.builder().deviceId(event.deviceId().value()).build();
        po.setDrumStatus("LOCKED");
        po.setCurrentColumn(event.toColumn());
        po.setColumnCount(6);
        po.setUpdateTime(LocalDateTime.now());
        if (existing == null) {
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
        log.info("[DrumView] 投影更新 | deviceId={}, alignedColumn={}", event.deviceId().value(), event.toColumn());
    }
}
