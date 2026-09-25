package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.port.repository.DeviceSeedPort;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/**
 * 设备资源播种：按布局批量生成盘匣（含槽位占用）与光盘台账。
 * <p>默认布局 6 列 × 15 层 × 5 盘匣 × 12 盘 → 450 盘匣 / 5400 光盘。
 * 批量写入使用 MyBatis-Plus Service 的 saveBatch；仅写库，不发领域事件。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeviceSeedAdapter implements DeviceSeedPort {

    private static final int BATCH_SIZE = 500;

    private final MagazineService magazineService;
    private final DiscService discService;

    @Override
    @Transactional
    public void seedMagazinesAndDiscs(long deviceId,
                                      int columns,
                                      int layers,
                                      int magazinesPerLayer,
                                      int slotsPerMagazine) {
        long t0 = System.currentTimeMillis();

        // 防重：已有台账则跳过（幂等，避免重复注册时主键冲突）
        if (magazineService.count() > 0) {
            log.info("[DeviceSeed] 台账已存在，跳过播种");
            return;
        }

        List<MagazinePO> magazines = new ArrayList<>();
        List<DiscPO> discs = new ArrayList<>();
        long magazineId = 0;
        long discId = 0;

        for (int c = 1; c <= columns; c++) {
            for (int l = 1; l <= layers; l++) {
                for (int m = 1; m <= magazinesPerLayer; m++) {
                    magazineId++;
                    StringJoiner slots = new StringJoiner(",");
                    for (int d = 1; d <= slotsPerMagazine; d++) {
                        discId++;
                        slots.add(d + ":" + discId);
                        discs.add(DiscPO.builder()
                                .id(discId)
                                .discCode("DISC-" + discId)
                                .homeColumn(c)
                                .homeLayer(l)
                                .homeSlot(m)
                                .homeDiscIndex(d)
                                .status("IN_LIBRARY")
                                .curColumn(c)
                                .curLayer(l)
                                .curSlot(m)
                                .curDiscIndex(d)
                                .deviceId(deviceId)
                                .build());
                    }
                    magazines.add(MagazinePO.builder()
                            .id(magazineId)
                            .columnNo(c)
                            .layerNo(l)
                            .magazineNo(m)
                            .openState("CLOSED")
                            .slots(slots.toString())
                            .build());
                }
            }
        }

        discService.saveBatch(discs, BATCH_SIZE);
        magazineService.saveBatch(magazines, BATCH_SIZE);

        log.info("[DeviceSeed] 播种完成 | 盘匣={}, 光盘={}, 耗时={}ms",
                magazineId, discId, System.currentTimeMillis() - t0);
    }
}
