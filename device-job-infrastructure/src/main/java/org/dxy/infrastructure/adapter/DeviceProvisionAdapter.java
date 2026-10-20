package org.dxy.infrastructure.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DeviceProvisionPort;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.infrastructure.dao.service.DiscLocationViewService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveLedgerViewService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.infrastructure.dao.service.MagazineViewService;
import org.dxy.infrastructure.dao.service.RobotArmViewService;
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
import java.util.List;
import java.util.StringJoiner;

/**
 * 设备建档适配器：收到型号后，按型号默认配置一次性建立全部档案（同一事务）。
 * <ul>
 *   <li>聚合表：{@code device}、{@code robot_arm}、{@code drive}、{@code magazine}、{@code disc}</li>
 *   <li>台账视图：{@code robot_arm_view}、{@code drive_ledger_view}、{@code magazine_view}、{@code disc_location_view}</li>
 * </ul>
 * <p>450 盘匣 / 5400 光盘用批量写入（MyBatis-Plus saveBatch），
 * 避免逐条保存聚合时发布上万条领域事件。台账已建时跳过播种（幂等）。</p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class DeviceProvisionAdapter implements DeviceProvisionPort {

    private static final int BATCH_SIZE = 500;
    private static final long DEFAULT_ROBOT_ID = 1L;
    private static final String MAGAZINE_CLOSED = "CLOSED";
    private static final String DISC_IN_LIBRARY = "IN_LIBRARY";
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

    private void seedMagazinesAndDiscs(long deviceId, Drum drum, LocalDateTime now) {
        List<MagazinePO> magazines = new ArrayList<>();
        List<MagazineViewPO> magazineViews = new ArrayList<>();
        List<DiscPO> discs = new ArrayList<>();
        List<DiscLocationViewPO> discViews = new ArrayList<>();
        long magazineId = 0;
        long discId = 0;

        for (int c = 1; c <= drum.getColumns(); c++) {
            for (int l = 1; l <= drum.getLayers(); l++) {
                for (int m = 1; m <= drum.getMagazinesPerLayer(); m++) {
                    magazineId++;
                    StringJoiner slots = new StringJoiner(",");
                    for (int d = 1; d <= drum.getSlotsPerMagazine(); d++) {
                        discId++;
                        String discCode = "DISC-" + discId;
                        String positionKey = DiscPosition.builder()
                                .column(c).layer(l).slot(m).discIndex(d)
                                .build().positionKey();
                        slots.add(d + ":" + discId);
                        discs.add(DiscPO.builder()
                                .id(discId)
                                .discCode(discCode)
                                .homeMagazineId(magazineId)
                                .homeSlotIndex(d)
                                .currentType("IN_MAGAZINE_SLOT")
                                .currentMagazineId(magazineId)
                                .currentSlotIndex(d)
                                .status(DISC_IN_LIBRARY)
                                .deviceId(deviceId)
                                .build());
                        discViews.add(DiscLocationViewPO.builder()
                                .discId(discId)
                                .discCode(discCode)
                                .status(DISC_IN_LIBRARY)
                                .deviceId(deviceId)
                                .currentLocation(positionKey)
                                .updateTime(now)
                                .build());
                    }
                    magazines.add(MagazinePO.builder()
                            .id(magazineId)
                            .columnNo(c)
                            .layerNo(l)
                            .magazineNo(m)
                            .openState(MAGAZINE_CLOSED)
                            .slots(slots.toString())
                            .build());
                    magazineViews.add(MagazineViewPO.builder()
                            .magazineId(magazineId)
                            .columnNo(c)
                            .layerNo(l)
                            .openState(MAGAZINE_CLOSED)
                            .slots(slots.toString())
                            .updateTime(now)
                            .build());
                }
            }
        }

        discService.saveBatch(discs, BATCH_SIZE);
        magazineService.saveBatch(magazines, BATCH_SIZE);
        discLocationViewService.saveBatch(discViews, BATCH_SIZE);
        magazineViewService.saveBatch(magazineViews, BATCH_SIZE);
    }
}
