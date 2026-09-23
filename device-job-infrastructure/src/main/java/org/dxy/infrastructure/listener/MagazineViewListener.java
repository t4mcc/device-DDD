package org.dxy.infrastructure.listener;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.eventbus.Subscribe;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.listener.EventListener;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.magazine.SlotOccupiedEvent;
import org.dxy.domain.event.magazine.SlotReleasedEvent;
import org.dxy.infrastructure.dao.mapper.MagazineViewMapper;
import org.dxy.type.po.MagazineViewPO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 盘匣台账读模型投影（MagazineView）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MagazineViewListener implements EventListener<MagazineOpenedEvent> {

    private final MagazineViewMapper mapper;

    @Subscribe
    @Override
    public void on(MagazineOpenedEvent event) {
        upsert(event.magazineId().value(), po -> po.setOpenState("OPEN"));
    }

    @Subscribe
    public void on(MagazineClosedEvent event) {
        upsert(event.magazineId().value(), po -> po.setOpenState("CLOSED"));
    }

    @Subscribe
    public void on(SlotOccupiedEvent event) {
        upsert(event.magazineId().value(), po -> {
            Map<Integer, Long> slots = parse(po.getSlots());
            slots.put(event.slotIndex(), event.discId().value());
            po.setSlots(format(slots));
        });
    }

    @Subscribe
    public void on(SlotReleasedEvent event) {
        upsert(event.magazineId().value(), po -> {
            Map<Integer, Long> slots = parse(po.getSlots());
            slots.remove(event.slotIndex());
            po.setSlots(format(slots));
        });
    }

    private void upsert(Long magazineId, java.util.function.Consumer<MagazineViewPO> mutator) {
        QueryWrapper<MagazineViewPO> wrapper = new QueryWrapper<>();
        wrapper.eq("magazine_id", magazineId);
        MagazineViewPO existing = mapper.selectOne(wrapper);
        MagazineViewPO po = existing != null ? existing : MagazineViewPO.builder().magazineId(magazineId).build();
        mutator.accept(po);
        po.setUpdateTime(LocalDateTime.now());
        if (existing == null) {
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
        log.info("[MagazineView] 投影更新 | magazineId={}, slots={}", magazineId, po.getSlots());
    }

    private Map<Integer, Long> parse(String text) {
        Map<Integer, Long> slots = new HashMap<>();
        if (text == null || text.isBlank()) {
            return slots;
        }
        for (String part : text.split(",")) {
            String[] kv = part.split(":");
            if (kv.length == 2) {
                slots.put(Integer.parseInt(kv[0].trim()), Long.parseLong(kv[1].trim()));
            }
        }
        return slots;
    }

    private String format(Map<Integer, Long> slots) {
        StringBuilder sb = new StringBuilder();
        slots.forEach((k, v) -> {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(k).append(':').append(v);
        });
        return sb.toString();
    }
}
