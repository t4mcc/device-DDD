package org.dxy.infrastructure.adapter;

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
import org.dxy.infrastructure.converter.DiscConverter;
import org.dxy.infrastructure.converter.MagazineConverter;
import org.dxy.infrastructure.dao.service.DiscLocationViewService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveLedgerViewService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.infrastructure.dao.service.MagazineViewService;
import org.dxy.infrastructure.dao.service.RobotArmViewService;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.MagazineOpenState;
import org.dxy.type.po.DiscLocationViewPO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DriveLedgerViewPO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.po.MagazineViewPO;
import org.dxy.type.po.RobotArmViewPO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 设备建档适配器：收到型号后，按型号默认配置一次性建立全部档案（同一事务）。
 * <ul>
 *   <li>聚合表：{@code device}、{@code drive}、{@code magazine}、{@code disc}</li>
 *   <li>台账视图：{@code robot_arm_view}、{@code drive_ledger_view}、{@code magazine_view}、{@code disc_location_view}</li>
 * </ul>
 * <p>盘匣/光盘按型号配置通过领域工厂创建，再批量落库（saveBatch），
 * 避免逐条保存聚合时发布上万条领域事件。台账已建时跳过播种（幂等）。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeviceProvisionAdapter implements DeviceProvisionPort {

    private static final int BATCH_SIZE = 500;
    private static final String ROBOT_IDLE = "IDLE";
    private static final String DRIVE_IDLE = "IDLE";
    private static final String TRAY_RETRACTED = "RETRACTED";

    private final DeviceRepository deviceRepository;
    private final DriveRepository driveRepository;
    private final MagazineService magazineService;
    private final DiscService discService;
    private final MagazineViewService magazineViewService;
    private final DiscLocationViewService discLocationViewService;
    private final RobotArmViewService robotArmViewService;
    private final DriveLedgerViewService driveLedgerViewService;
    private final MagazineConverter magazineConverter;
    private final DiscConverter discConverter;

    @Override
    @Transactional
    public Device provision(long deviceId, String ip, Integer port, DeviceModel model) {
        long t0 = System.currentTimeMillis();
        if (model == null) {
            throw new IllegalArgumentException("设备型号不能为空");
        }
        Drum drum = model.drum();
        int drives = model.getDrives();
        LocalDateTime now = LocalDateTime.now();
        // 台账是否已建：已建则只刷新设备/机械手/光驱聚合，不再重复播种
        boolean firstProvision = magazineService.count() == 0;

        // 1. 设备聚合（含机械手子实体）
        Device device = Device.register(DeviceId.builder().value(deviceId).build(), ip, port, model);
        deviceRepository.save(device);

        // 2. 机械手台账（机械手已作为 device 聚合子实体随设备建档，按 deviceId 标识）
        if (firstProvision) {
            robotArmViewService.save(RobotArmViewPO.builder()
                    .deviceId(deviceId)
                    .status(ROBOT_IDLE)
                    .zPosition(0)
                    .updateTime(now)
                    .build());
        }

        // 3. 光驱聚合 + 台账（数量由型号配置决定）
        List<DriveLedgerViewPO> driveViews = new ArrayList<>();
        for (int i = 1; i <= drives; i++) {
            DriveId driveId = DriveId.builder().value((long) i).build();
            if (driveRepository.getById(driveId) == null) {
                driveRepository.save(Drive.create(driveId, deviceId));
            }
            if (firstProvision) {
                driveViews.add(DriveLedgerViewPO.builder()
                        .deviceId(deviceId)
                        .driveId((long) i)
                        .status(DRIVE_IDLE)
                        .trayState(TRAY_RETRACTED)
                        .updateTime(now)
                        .build());
            }
        }
        if (!driveViews.isEmpty()) {
            driveLedgerViewService.saveBatch(driveViews, BATCH_SIZE);
        }

        // 4. 盘匣/光盘聚合表 + 台账视图
        if (firstProvision) {
            seedMagazinesAndDiscs(deviceId, drum, now);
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
    private void seedMagazinesAndDiscs(long deviceId, Drum drum, LocalDateTime now) {
        List<Magazine> magazines = new ArrayList<>();
        List<Disc> discs = new ArrayList<>();
        List<MagazineViewPO> magazineViews = new ArrayList<>();
        List<DiscLocationViewPO> discViews = new ArrayList<>();
        long magazineId = 0;
        long discId = 0;

        for (int c = 1; c <= drum.getColumns(); c++) {
            for (int l = 1; l <= drum.getLayers(); l++) {
                for (int m = 1; m <= drum.getMagazinesPerLayer(); m++) {
                    magazineId++;
                    MagazineId mid = MagazineId.builder().value(magazineId).build();
                    Map<Integer, DiscId> slots = new HashMap<>();
                    StringJoiner slotText = new StringJoiner(",");

                    for (int d = 1; d <= drum.getSlotsPerMagazine(); d++) {
                        discId++;
                        DiscId did = DiscId.builder().value(discId).build();
                        String discCode = "DISC-" + discId;
                        DiscLocation home = new DiscLocation.InMagazineSlot(mid, d);
                        Disc disc = Disc.load(did, discCode, home, DiscStatus.IN_LIBRARY, home, deviceId);
                        discs.add(disc);
                        slots.put(d, did);
                        slotText.add(d + ":" + discId);
                        discViews.add(DiscLocationViewPO.builder()
                                .discId(discId)
                                .discCode(discCode)
                                .status(DiscStatus.IN_LIBRARY.name())
                                .deviceId(deviceId)
                                .currentLocation(magazinePosition(c, l, m, d).positionKey())
                                .updateTime(now)
                                .build());
                    }

                    Magazine magazine = Magazine.load(mid, c, l, m, MagazineOpenState.CLOSED, slots);
                    magazines.add(magazine);
                    magazineViews.add(MagazineViewPO.builder()
                            .magazineId(magazineId)
                            .columnNo(c)
                            .layerNo(l)
                            .openState(MagazineOpenState.CLOSED.name())
                            .slots(slotText.toString())
                            .updateTime(now)
                            .build());
                }
            }
        }

        discService.saveBatch(discs.stream().map(discConverter::toPO).toList(), BATCH_SIZE);
        magazineService.saveBatch(magazines.stream().map(magazineConverter::toPO).toList(), BATCH_SIZE);
        discLocationViewService.saveBatch(discViews, BATCH_SIZE);
        magazineViewService.saveBatch(magazineViews, BATCH_SIZE);
    }

    private org.dxy.domain.model.vo.DiscPosition magazinePosition(int c, int l, int m, int d) {
        return org.dxy.domain.model.vo.DiscPosition.builder()
                .column(c).layer(l).slot(m).discIndex(d)
                .build();
    }
}
