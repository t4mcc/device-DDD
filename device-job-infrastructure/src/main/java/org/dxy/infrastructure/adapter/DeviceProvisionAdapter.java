package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DeviceProvisionPort;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.MagazineOpenState;
import org.dxy.type.po.MagazinePO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 设备建档适配器：收到型号后，按型号默认配置一次性建立全部档案（同一事务）。
 * <ul>
 *   <li>聚合表：{@code device}、{@code drive}、{@code magazine}、{@code disc}</li>
 * </ul>
 * <p>盘匣/光盘按型号配置通过领域工厂创建，再批量落库（saveBatch），
 * 避免逐条保存聚合时发布上万条领域事件。已建档时跳过播种（幂等）。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeviceProvisionAdapter implements DeviceProvisionPort {

    private static final int BATCH_SIZE = 500;

    private final DeviceRepository deviceRepository;
    private final DriveRepository driveRepository;
    private final MagazineService magazineService;
    private final DiscService discService;
    private final MagazineConverter magazineConverter;
    private final DiscConverter discConverter;
    private final IdGenerator idGenerator;

    @Override
    @Transactional
    public Device provision(long deviceId, String ip, Integer port, DeviceModel model) {
        long t0 = System.currentTimeMillis();
        if (model == null) {
            throw new IllegalArgumentException("设备型号不能为空");
        }
        Drum drum = model.drum();
        int drives = model.getDrives();
        // 该设备是否已播种：多设备下不能再用全表 count 判断
        boolean alreadyProvisioned = magazineService.count(
                new LambdaQueryWrapper<MagazinePO>().eq(MagazinePO::getDeviceId, deviceId)) > 0;

        // 1. 设备聚合（含机械手子实体）
        Device device = Device.register(DeviceId.builder().value(deviceId).build(), ip, port, model);
        deviceRepository.save(device);

        // 2. 光驱聚合（数量由型号配置决定；ID 全局唯一）
        if (!alreadyProvisioned) {
            for (int i = 0; i < drives; i++) {
                long generated = idGenerator.generateId();
                DriveId driveId = DriveId.builder().value(generated).build();
                driveRepository.save(Drive.create(driveId, deviceId));
            }
        }

        // 3. 盘匣/光盘聚合（按设备幂等）
        if (!alreadyProvisioned) {
            seedMagazinesAndDiscs(deviceId, drum);
        }

        log.info("[设备建档] 完成 | deviceId={}, model={}, 光驱={}, 盘匣={}, 光盘={}, 耗时={}ms",
                deviceId, model.getCode(), drives,
                (long) drum.getColumns() * drum.getLayers() * drum.getMagazinesPerLayer(),
                (long) drum.getColumns() * drum.getLayers() * drum.getMagazinesPerLayer()
                        * drum.getSlotsPerMagazine(),
                System.currentTimeMillis() - t0);
        return device;
    }

    /**
     * 按型号配置创建盘匣与光盘（领域工厂），再批量落库。
     * <p>不逐条走仓储保存，避免 450 盘匣 / 5400 光盘产生海量领域事件。</p>
     */
    private void seedMagazinesAndDiscs(long deviceId, Drum drum) {
        List<Magazine> magazines = new ArrayList<>();
        List<Disc> discs = new ArrayList<>();
        DeviceId device = DeviceId.builder().value(deviceId).build();

        for (int c = 1; c <= drum.getColumns(); c++) {
            for (int l = 1; l <= drum.getLayers(); l++) {
                for (int m = 1; m <= drum.getMagazinesPerLayer(); m++) {
                    long magazineId = idGenerator.generateId();
                    MagazineId mid = MagazineId.builder().value(magazineId).build();
                    Map<Integer, DiscId> slots = new HashMap<>();
                    StringJoiner slotText = new StringJoiner(",");

                    for (int d = 1; d <= drum.getSlotsPerMagazine(); d++) {
                        long discId = idGenerator.generateId();
                        DiscId did = DiscId.builder().value(discId).build();
                        String discCode = "DISC-" + discId;
                        DiscLocation home = new DiscLocation.InMagazineSlot(mid, d);
                        Disc disc = Disc.load(did, discCode, home, DiscStatus.IN_LIBRARY, home, deviceId);
                        discs.add(disc);
                        slots.put(d, did);
                        slotText.add(d + ":" + discId);
                    }

                    Magazine magazine = Magazine.load(device, mid, c, l, m, MagazineOpenState.CLOSED, slots);
                    magazines.add(magazine);
                }
            }
        }

        discService.saveBatch(discs.stream().map(discConverter::toPO).toList(), BATCH_SIZE);
        magazineService.saveBatch(magazines.stream().map(magazineConverter::toPO).toList(), BATCH_SIZE);
    }
}
