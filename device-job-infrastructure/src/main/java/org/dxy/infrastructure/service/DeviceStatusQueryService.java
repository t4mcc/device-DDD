package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscLocationType;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MagazineOpenState;
import org.dxy.domain.model.vo.MagazinePosition;
import org.dxy.domain.model.vo.TrayState;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.infrastructure.device.AxisResolver;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.vo.DeviceVO;
import org.dxy.type.vo.DiscVO;
import org.dxy.type.vo.DriveVO;
import org.dxy.type.vo.DrumVO;
import org.dxy.type.vo.MagazineVO;
import org.dxy.type.vo.RobotVO;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 设备状态查询服务（只读）：直接查询写侧 PO，在应用层组装 DTO。
 * <p>不依赖任何 {@code *_view} 读模型表。</p>
 */
@Service
@RequiredArgsConstructor
public class DeviceStatusQueryService {

    private final DeviceService deviceService;
    private final DriveService driveService;
    private final MagazineService magazineService;
    private final DiscService discService;

    public DrumVO getDrum(Long deviceId) {
        DevicePO po = deviceService.getById(deviceId);
        if (po == null) {
            return null;
        }
        return DrumVO.builder()
                .deviceId(po.getId())
                .columns(po.getColumns())
                .layers(po.getLayers())
                .magazinesPerLayer(po.getMagazines())
                .slotsPerMagazine(po.getSlotsPerMagazine())
                .status(po.getDrumStatus())
                .currentColumn(po.getCurrentColumn())
                .build();
    }

    public List<DriveVO> getDrives(Long deviceId) {
        LambdaQueryWrapper<DrivePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DrivePO::getDeviceId, deviceId).orderByAsc(DrivePO::getId);
        return driveService.list(wrapper).stream()
                .map(this::toDriveVO)
                .toList();
    }

    public RobotVO getRobot(Long deviceId) {
        DevicePO po = deviceService.getById(deviceId);
        if (po == null) {
            return null;
        }
        return RobotVO.builder()
                .deviceId(po.getId())
                .status(po.getRobotStatus())
                .carryingDiscId(po.getRobotCarryingDiscId())
                .zPosition(robotZ(po))
                .build();
    }

    public List<MagazineVO> getMagazines(Long deviceId) {
        LambdaQueryWrapper<MagazinePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MagazinePO::getDeviceId, deviceId).orderByAsc(MagazinePO::getId);
        Map<Long, Map<Integer, Long>> slotOccupancy = loadSlotOccupancy(deviceId);
        return magazineService.list(wrapper).stream()
                .map(po -> toMagazineVO(po, slotOccupancy.get(po.getId())))
                .toList();
    }

    /** 槽位占用由光盘当前位置投影，盘匣聚合不再维护槽位映射。 */
    private Map<Long, Map<Integer, Long>> loadSlotOccupancy(Long deviceId) {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getDeviceId, deviceId)
                .eq(DiscPO::getCurrentType, DiscLocationType.IN_MAGAZINE_SLOT.name());
        Map<Long, Map<Integer, Long>> occupancy = new HashMap<>();
        for (DiscPO disc : discService.list(wrapper)) {
            if (disc.getCurrentMagazineId() == null || disc.getCurrentSlotIndex() == null) {
                continue;
            }
            occupancy.computeIfAbsent(disc.getCurrentMagazineId(), key -> new TreeMap<>())
                    .put(disc.getCurrentSlotIndex(), disc.getId());
        }
        return occupancy;
    }

    public List<DiscVO> getDiscs(Long deviceId) {
        LambdaQueryWrapper<DiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscPO::getDeviceId, deviceId).orderByAsc(DiscPO::getId);
        return discService.list(wrapper).stream()
                .map(this::toDiscVO)
                .toList();
    }

    /** 设备列表/Tab：只返回摘要，不查询光驱、机械手、盘匣与光盘。 */
    public List<org.dxy.type.vo.DeviceSummaryVO> getSummaries() {
        return deviceService.list().stream()
                .map(po -> org.dxy.type.vo.DeviceSummaryVO.builder()
                        .deviceId(po.getId())
                        .deviceName(deviceName(po))
                        .model(po.getModel())
                        .status(po.getStatus())
                        .activated(po.getActivated())
                        .build())
                .toList();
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

    public DeviceVO getStatus(Long deviceId) {
        DevicePO po = deviceService.getById(deviceId);
        if (po == null) {
            return null;
        }
        return DeviceVO.builder()
                .deviceId(po.getId())
                .ip(po.getIp())
                .port(po.getPort())
                .model(po.getModel())
                .status(po.getStatus())
                .activated(po.getActivated())
                .drum(getDrum(deviceId))
                .drives(getDrives(deviceId))
                .robot(getRobot(deviceId))
                .magazines(getMagazines(deviceId))
                .build();
    }

    private DriveVO toDriveVO(DrivePO po) {
        return DriveVO.builder()
                .deviceId(po.getDeviceId())
                .driveId(po.getId())
                .status(po.getStatus())
                .currentDiscId(po.getCurrentDiscId())
                .trayState(po.getTrayState())
                .trayOpen(TrayState.EJECTED.name().equalsIgnoreCase(po.getTrayState()))
                .build();
    }

    private MagazineVO toMagazineVO(MagazinePO po, Map<Integer, Long> slots) {
        return MagazineVO.builder()
                .magazineId(po.getId())
                .columnNo(po.getColumnNo())
                .layerNo(po.getLayerNo())
                .openState(po.getOpenState())
                .slots(serializeSlots(slots))
                .open(MagazineOpenState.OPEN.name().equalsIgnoreCase(po.getOpenState()))
                .build();
    }

    private String serializeSlots(Map<Integer, Long> slots) {
        if (slots == null || slots.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        slots.forEach((slotIndex, discId) -> {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(slotIndex).append(':').append(discId);
        });
        return sb.toString();
    }

    private DiscVO toDiscVO(DiscPO po) {
        return DiscVO.builder()
                .discId(po.getId())
                .discCode(po.getDiscCode())
                .serialNumber(po.getSerialNumber())
                .model(po.getModel())
                .capacityBytes(capacityBytesOf(po.getModel()))
                .usableCapacityBytes(usableCapacityBytesOf(po.getModel()))
                .usedCapacity(po.getUsedCapacity() != null ? po.getUsedCapacity() : 0L)
                .status(po.getStatus())
                .manuallyDisabled(Boolean.TRUE.equals(po.getManuallyDisabled()))
                .currentLocation(locationOf(po))
                .currentDriveId(po.getCurrentDriveId())
                .build();
    }

    /** 标称容量由型号推导；型号未登记或未知时返回 null。 */
    private Long capacityBytesOf(String modelCode) {
        DiscModel model = DiscModel.fromModelOrNull(modelCode);
        return model != null ? model.getCapacity() : null;
    }

    /** 实际可写容量由型号推导；型号未登记或未知时返回 null。 */
    private Long usableCapacityBytesOf(String modelCode) {
        DiscModel model = DiscModel.fromModelOrNull(modelCode);
        return model != null ? model.getUsableCapacity() : null;
    }

    /** 由写侧位置字段推导台账字符串；盘匣坐标从 magazine PO 取。 */
    private String locationOf(DiscPO po) {
        if (DiscLocationType.IN_MAGAZINE_SLOT.name().equalsIgnoreCase(po.getCurrentType())
                && po.getCurrentMagazineId() != null) {
            MagazinePO magazine = magazineService.getById(po.getCurrentMagazineId());
            if (magazine == null) {
                return null;
            }
            return formatPosition(new DiscPosition(
                    magazine.getColumnNo(),
                    magazine.getLayerNo(),
                    magazine.getMagazineNo(),
                    po.getCurrentSlotIndex() != null ? po.getCurrentSlotIndex() : 1));
        }
        if (DiscLocationType.IN_DRIVE.name().equalsIgnoreCase(po.getCurrentType())
                && po.getCurrentDriveId() != null) {
            return "DRIVE:" + po.getCurrentDriveId();
        }
        return null;
    }

    private String formatPosition(DiscPosition position) {
        return position.column() + "-" + position.layer() + "-"
                + position.magazineSlot() + "-" + position.discSlot();
    }

    private Integer robotZ(DevicePO po) {
        if (po.getRobotTargetDriveId() != null) {
            List<DriveVO> drives = getDrives(po.getId());
            for (int i = 0; i < drives.size(); i++) {
                if (po.getRobotTargetDriveId().equals(drives.get(i).driveId())) {
                    return AxisResolver.zForDriveIndex(i);
                }
            }
            return 0;
        }
        if (po.getRobotTargetLayer() != null && po.getRobotTargetSlot() != null) {
            int column = po.getRobotTargetColumn() != null && po.getRobotTargetColumn() > 0
                    ? po.getRobotTargetColumn() : 1;
            return AxisResolver.zFor(CarryTarget.toMagazine(new MagazinePosition(
                    column, po.getRobotTargetLayer(), po.getRobotTargetSlot())));
        }
        return 0;
    }
}
