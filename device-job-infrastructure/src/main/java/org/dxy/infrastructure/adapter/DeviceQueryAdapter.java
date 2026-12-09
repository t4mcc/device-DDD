package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.out.DeviceQueryPort;
import org.dxy.domain.model.vo.DiscLocationType;
import org.dxy.domain.model.vo.TrayState;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DiscSideService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DiscSidePO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.vo.DiscSideVO;
import org.dxy.type.vo.device.DeviceColumnVO;
import org.dxy.type.vo.device.DeviceDetailVO;
import org.dxy.type.vo.device.DeviceDiscVO;
import org.dxy.type.vo.device.DeviceDriveVO;
import org.dxy.type.vo.device.DeviceLayerVO;
import org.dxy.type.vo.device.DeviceMagazineVO;
import org.dxy.type.vo.device.DeviceRobotVO;
import org.dxy.type.vo.device.DeviceSlotVO;
import org.dxy.type.vo.device.DeviceSummaryVO;
import org.dxy.type.vo.device.DeviceTopologyVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 设备查询适配器：直接查询写侧 PO，在适配器内组装查询 VO。
 * <p>不依赖任何 {@code *_view} 读模型表。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceQueryAdapter implements DeviceQueryPort {

    private static final String SLOT_OCCUPIED = "OCCUPIED";
    private static final String SLOT_EMPTY = "EMPTY";
    private static final String OPEN_STATE_CLOSED = "CLOSED";

    private final DeviceService deviceService;
    private final DriveService driveService;
    private final MagazineService magazineService;
    private final DiscService discService;
    private final DiscSideService discSideService;

    @Override
    public List<DeviceSummaryVO> listDevices() {
        return deviceService.list().stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    public Optional<DeviceDetailVO> getDeviceDetail(DeviceId deviceId) {
        DevicePO device = deviceService.getById(deviceId.value());
        if (device == null) {
            return Optional.empty();
        }
        List<MagazinePO> magazines = listMagazines(deviceId.value());
        List<DiscPO> discs = listDiscs(deviceId.value());
        Map<Long, Integer> occupiedByMagazine = countOccupiedByMagazine(discs);

        List<DeviceColumnVO> columns = buildColumns(device, magazines, occupiedByMagazine);
        List<DeviceDriveVO> drives = buildDrives(deviceId.value(), discs);
        DeviceRobotVO robot = buildRobot(device, discs);

        int slotsPerMagazine = valueOrZero(device.getSlotsPerMagazine());
        DeviceTopologyVO topology = DeviceTopologyVO.builder()
                .columns(valueOrZero(device.getColumns()))
                .layers(valueOrZero(device.getLayers()))
                .magazinesPerLayer(valueOrZero(device.getMagazines()))
                .slotsPerMagazine(slotsPerMagazine)
                .build();

        return Optional.of(DeviceDetailVO.builder()
                .deviceId(device.getId())
                .deviceName(deviceName(device))
                .deviceModel(device.getModel())
                .deviceIp(device.getIp())
                .devicePort(device.getPort())
                .active(Boolean.TRUE.equals(device.getActivated()))
                .status(device.getStatus())
                .topology(topology)
                .drumStatus(device.getDrumStatus())
                .currentColumn(device.getCurrentColumn())
                .magazineCount(magazines.size())
                .discCount(discs.size())
                .columns(columns)
                .drives(drives)
                .robot(robot)
                .build());
    }

    @Override
    public Optional<List<DeviceSlotVO>> listMagazineSlots(long magazineId) {
        MagazinePO magazine = magazineService.getById(magazineId);
        if (magazine == null) {
            return Optional.empty();
        }
        DevicePO device = magazine.getDeviceId() != null ? deviceService.getById(magazine.getDeviceId()) : null;
        int slotCount = device != null ? valueOrZero(device.getSlotsPerMagazine()) : 0;

        List<DiscPO> discs = discService.list(new LambdaQueryWrapper<DiscPO>()
                .eq(DiscPO::getCurrentType, DiscLocationType.IN_MAGAZINE_SLOT.name())
                .eq(DiscPO::getCurrentMagazineId, magazineId));
        Map<Integer, DiscPO> discBySlot = discs.stream()
                .filter(disc -> disc.getCurrentSlotIndex() != null)
                .collect(Collectors.toMap(DiscPO::getCurrentSlotIndex, disc -> disc, (left, right) -> left));
        if (slotCount <= 0) {
            slotCount = discBySlot.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        }

        Map<Long, List<DiscSidePO>> sidesByDisc = loadSides(discBySlot.values().stream().map(DiscPO::getId).toList());
        List<DeviceSlotVO> slots = new ArrayList<>(slotCount);
        for (int position = 1; position <= slotCount; position++) {
            DiscPO disc = discBySlot.get(position);
            slots.add(DeviceSlotVO.builder()
                    .position(position)
                    .state(disc == null ? SLOT_EMPTY : SLOT_OCCUPIED)
                    .disc(disc == null ? null : toDisc(disc, sidesByDisc.getOrDefault(disc.getId(), List.of())))
                    .build());
        }
        return Optional.of(slots);
    }

    private DeviceSummaryVO toSummary(DevicePO po) {
        return DeviceSummaryVO.builder()
                .deviceId(po.getId())
                .deviceName(deviceName(po))
                .deviceModel(po.getModel())
                .status(po.getStatus())
                .active(Boolean.TRUE.equals(po.getActivated()))
                .build();
    }

    private List<MagazinePO> listMagazines(Long deviceId) {
        return magazineService.list(new LambdaQueryWrapper<MagazinePO>()
                .eq(MagazinePO::getDeviceId, deviceId)
                .orderByAsc(MagazinePO::getColumnNo)
                .orderByAsc(MagazinePO::getLayerNo)
                .orderByAsc(MagazinePO::getMagazineNo)
                .orderByAsc(MagazinePO::getId));
    }

    private List<DiscPO> listDiscs(Long deviceId) {
        return discService.list(new LambdaQueryWrapper<DiscPO>()
                .eq(DiscPO::getDeviceId, deviceId)
                .orderByAsc(DiscPO::getId));
    }

    /** 盘匣占用数由光盘当前位置投影，盘匣聚合不再维护槽位映射。 */
    private Map<Long, Integer> countOccupiedByMagazine(List<DiscPO> discs) {
        Map<Long, Integer> occupied = new HashMap<>();
        discs.stream()
                .filter(disc -> DiscLocationType.IN_MAGAZINE_SLOT.name().equalsIgnoreCase(disc.getCurrentType()))
                .filter(disc -> disc.getCurrentMagazineId() != null)
                .forEach(disc -> occupied.merge(disc.getCurrentMagazineId(), 1, Integer::sum));
        return occupied;
    }

    private List<DeviceColumnVO> buildColumns(DevicePO device, List<MagazinePO> magazines,
                                               Map<Long, Integer> occupiedByMagazine) {
        Map<Integer, Map<Integer, List<MagazinePO>>> grouped = groupMagazines(magazines);
        int slotsPerMagazine = valueOrZero(device.getSlotsPerMagazine());
        int[] globalIndex = {0};

        List<Integer> columnIndexes = valueOrZero(device.getColumns()) > 0
                ? IntStream.rangeClosed(1, device.getColumns()).boxed().toList()
                : new ArrayList<>(grouped.keySet());

        return columnIndexes.stream()
                .map(columnIndex -> {
                    Map<Integer, List<MagazinePO>> layerMap = grouped.getOrDefault(columnIndex, Map.of());
                    List<Integer> layerIndexes = valueOrZero(device.getLayers()) > 0
                            ? IntStream.rangeClosed(1, device.getLayers()).boxed().toList()
                            : new ArrayList<>(layerMap.keySet());

                    List<DeviceLayerVO> layers = layerIndexes.stream()
                            .map(layerIndex -> {
                                List<MagazinePO> layerMagazines = new ArrayList<>(
                                        layerMap.getOrDefault(layerIndex, List.of()));
                                layerMagazines.sort(Comparator
                                        .comparing(MagazinePO::getMagazineNo, Comparator.nullsLast(Integer::compareTo))
                                        .thenComparing(MagazinePO::getId));

                                List<DeviceMagazineVO> magazineVOs = new ArrayList<>(layerMagazines.size());
                                for (int position = 0; position < layerMagazines.size(); position++) {
                                    MagazinePO magazine = layerMagazines.get(position);
                                    int magazineIndex = magazine.getMagazineNo() != null && magazine.getMagazineNo() > 0
                                            ? magazine.getMagazineNo()
                                            : position + 1;
                                    magazineVOs.add(DeviceMagazineVO.builder()
                                            .magazineId(magazine.getId())
                                            .columnIndex(columnIndex)
                                            .layerIndex(layerIndex)
                                            .magazineIndex(magazineIndex)
                                            .globalMagazineIndex(++globalIndex[0])
                                            .slotCount(slotsPerMagazine)
                                            .occupiedCount(occupiedByMagazine.getOrDefault(magazine.getId(), 0))
                                            .openState(magazine.getOpenState() != null
                                                    ? magazine.getOpenState()
                                                    : OPEN_STATE_CLOSED)
                                            .build());
                                }
                                return DeviceLayerVO.builder()
                                        .layerIndex(layerIndex)
                                        .magazines(magazineVOs)
                                        .build();
                            })
                            .toList();

                    return DeviceColumnVO.builder()
                            .columnIndex(columnIndex)
                            .layers(layers)
                            .build();
                })
                .toList();
    }

    private Map<Integer, Map<Integer, List<MagazinePO>>> groupMagazines(List<MagazinePO> magazines) {
        Map<Integer, Map<Integer, List<MagazinePO>>> grouped = new TreeMap<>();
        for (MagazinePO magazine : magazines) {
            int column = magazine.getColumnNo() != null && magazine.getColumnNo() > 0 ? magazine.getColumnNo() : 1;
            int layer = magazine.getLayerNo() != null && magazine.getLayerNo() > 0 ? magazine.getLayerNo() : 1;
            grouped.computeIfAbsent(column, key -> new TreeMap<>())
                    .computeIfAbsent(layer, key -> new ArrayList<>())
                    .add(magazine);
        }
        return grouped;
    }

    private List<DeviceDriveVO> buildDrives(Long deviceId, List<DiscPO> discs) {
        Map<Long, Long> discByDrive = discs.stream()
                .filter(disc -> DiscLocationType.IN_DRIVE.name().equalsIgnoreCase(disc.getCurrentType()))
                .filter(disc -> disc.getCurrentDriveId() != null)
                .collect(Collectors.toMap(DiscPO::getCurrentDriveId, DiscPO::getId, (left, right) -> left));

        List<DrivePO> drives = driveService.list(new LambdaQueryWrapper<DrivePO>()
                .eq(DrivePO::getDeviceId, deviceId)
                .orderByAsc(DrivePO::getId));
        return drives.stream()
                .map(drive -> DeviceDriveVO.builder()
                        .driveId(drive.getId())
                        .status(drive.getStatus())
                        .trayState(drive.getTrayState())
                        .trayOpen(TrayState.EJECTED.name().equalsIgnoreCase(drive.getTrayState()))
                        .currentDiscId(discByDrive.get(drive.getId()))
                        .build())
                .toList();
    }

    private DeviceRobotVO buildRobot(DevicePO device, List<DiscPO> discs) {
        Long carryingDiscId = discs.stream()
                .filter(disc -> DiscLocationType.CARRIED.name().equalsIgnoreCase(disc.getCurrentType()))
                .map(DiscPO::getId)
                .findFirst()
                .orElse(null);
        return DeviceRobotVO.builder()
                .status(device.getRobotStatus())
                .carryingDiscId(carryingDiscId)
                .build();
    }

    private DeviceDiscVO toDisc(DiscPO po, List<DiscSidePO> sidePOs) {
        List<DiscSideVO> sides = sidePOs.stream()
                .map(this::toDiscSideVO)
                .toList();
        return DeviceDiscVO.builder()
                .discId(po.getId())
                .discCode(po.getDiscCode())
                .model(po.getModel())
                .faceUpSide(po.getFaceUpSide() != null ? po.getFaceUpSide() : "A")
                .sides(sides)
                .build();
    }

    private DiscSideVO toDiscSideVO(DiscSidePO po) {
        return DiscSideVO.builder()
                .discSideId(po.getId())
                .side(po.getSide())
                .capacity(po.getCapacity())
                .usableCapacity(po.getUsableCapacity())
                .usedCapacity(po.getUsedCapacity())
                .status(po.getStatus())
                .disabled(Boolean.TRUE.equals(po.getDisabled()))
                .build();
    }

    private Map<Long, List<DiscSidePO>> loadSides(List<Long> discIds) {
        if (discIds.isEmpty()) {
            return Map.of();
        }
        return discSideService.list(new LambdaQueryWrapper<DiscSidePO>()
                        .in(DiscSidePO::getDiscId, discIds)
                        .orderByAsc(DiscSidePO::getSide))
                .stream()
                .collect(Collectors.groupingBy(DiscSidePO::getDiscId));
    }

    private String deviceName(DevicePO po) {
        if (po.getDeviceName() != null && !po.getDeviceName().isBlank()) {
            return po.getDeviceName();
        }
        if (po.getModel() != null && !po.getModel().isBlank()) {
            return po.getModel();
        }
        return "设备-" + po.getId();
    }

    private int valueOrZero(Integer value) {
        return value != null ? value : 0;
    }
}
