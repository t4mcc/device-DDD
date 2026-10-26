package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.constant.MagazineOpenState;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 转换器：Magazine 聚合 ↔ MagazinePO（槽位序列化）
 */
@Component
public class MagazineConverter {

    public MagazinePO toPO(Magazine magazine) {
        return MagazinePO.builder()
                .id(magazine.getMagazineId().value())
                .deviceId(magazine.getDeviceId() != null ? magazine.getDeviceId().value() : null)
                .columnNo(magazine.getColumn())
                .layerNo(magazine.getLayer())
                .magazineNo(magazine.getMagazineNo())
                .openState(magazine.getOpenState() != null ? magazine.getOpenState().name() : null)
                .slots(serializeSlots(magazine.getSlots()))
                .build();
    }

    public Magazine toDomain(MagazinePO po) {
        if (po == null) {
            return null;
        }
        return Magazine.load(
                po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null,
                MagazineId.builder().value(po.getId()).build(),
                po.getColumnNo(),
                po.getLayerNo(),
                po.getMagazineNo(),
                po.getOpenState() != null ? MagazineOpenState.valueOf(po.getOpenState()) : MagazineOpenState.CLOSED,
                deserializeSlots(po.getSlots())
        );
    }

    private String serializeSlots(Map<Integer, DiscId> slots) {
        if (slots == null || slots.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        slots.forEach((k, v) -> {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(k).append(':').append(v.value());
        });
        return sb.toString();
    }

    private Map<Integer, DiscId> deserializeSlots(String text) {
        Map<Integer, DiscId> slots = new HashMap<>();
        if (text == null || text.isBlank()) {
            return slots;
        }
        for (String part : text.split(",")) {
            String[] kv = part.split(":");
            if (kv.length == 2) {
                slots.put(Integer.parseInt(kv[0].trim()), DiscId.builder().value(Long.parseLong(kv[1].trim())).build());
            }
        }
        return slots;
    }
}
