package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscService;
import org.dxy.infrastructure.dao.service.DriveService;
import org.dxy.infrastructure.dao.service.MagazineService;
import org.dxy.infrastructure.device.AxisResolver;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscPO;
import org.dxy.type.po.DrivePO;
import org.dxy.type.po.MagazinePO;
import org.dxy.type.vo.DeviceLayoutVO;
import org.dxy.type.vo.DeviceStatusVO;
import org.dxy.type.vo.DiscStatusVO;
import org.dxy.type.vo.DriveStatusVO;
import org.dxy.type.vo.DrumStatusVO;
import org.dxy.type.vo.MagazineStatusVO;
import org.dxy.type.vo.RobotStatusVO;
import org.springframework.stereotype.Service;

import java.util.List;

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

    public DrumStatusVO getDrum(Long deviceId) {
        DevicePO po = deviceService.getById(deviceId);
        if (po == null) {
            return null;
        }
        return DrumStatusVO.builder()
                .deviceId(po.getId())
                .drumStatus(po.getDrumStatus())
                .currentColumn(po.getCurrentColumn())
                .columnCount(po.getColumns())
                .build();
    }

    public List<DriveStatusVO> getDrives(Long deviceId) {
        LambdaQueryWrapper<DrivePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DrivePO::getDeviceId, deviceId).orderByAsc(DrivePO::getId);
        return driveService.list(wrapper).stream()
                .map(this::toDriveVO)
                .toList();
    }

    public List<RobotStatusVO> getRobots(Long deviceId) {
        DevicePO po = deviceService.getById(deviceId);
        if (po == null) {
            return List.of();
        }
        return List.of(RobotStatusVO.builder()
                .deviceId(po.getId())
                .status(po.getRobotStatus())
                .carryingDiscId(po.getRobotCarryingDiscId())
                .zPosition(robotZ(po))
                .build());
    }

    public List<MagazineStatusVO> getMagazines(Long deviceId) {
        LambdaQueryWrapper<MagazinePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MagazinePO::getDeviceId, deviceId).orderByAsc(MagazinePO::getId);
        return magazineService.list(wrapper).stream()
                .map(this::toMagazineVO)
                .toList();
    }

    public List<DiscStatusVO> getDiscs(Long deviceId) {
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

    public DeviceStatusVO getStatus(Long deviceId) {
        DevicePO po = deviceService.getById(deviceId);
        if (po == null) {
            return null;
        }
        List<DriveStatusVO> drives = getDrives(deviceId);
        List<RobotStatusVO> robots = getRobots(deviceId);
        List<MagazineStatusVO> magazines = getMagazines(deviceId);
        return DeviceStatusVO.builder()
                .deviceId(po.getId())
                .ip(po.getIp())
                .port(po.getPort())
                .model(po.getModel())
                .status(po.getStatus())
                .activated(po.getActivated())
                .drumStatus(po.getDrumStatus())
                .currentColumn(po.getCurrentColumn())
                .lockOwnerTaskId(po.getLockOwnerTaskId())
                .layout(DeviceLayoutVO.builder()
                        .columns(po.getColumns())
                        .layers(po.getLayers())
                        .magazinesPerLayer(po.getMagazines())
                        .slotsPerMagazine(po.getSlotsPerMagazine())
                        .drives(po.getDrives() != null ? po.getDrives() : drives.size())
                        .build())
                .drives(drives)
                .robots(robots)
                .magazines(magazines)
                .build();
    }

    private DriveStatusVO toDriveVO(DrivePO po) {
        return DriveStatusVO.builder()
                .deviceId(po.getDeviceId())
                .driveId(po.getId())
                .status(po.getStatus())
                .currentDiscId(po.getCurrentDiscId())
                .trayState(po.getTrayState())
                .trayOpen("EJECTED".equalsIgnoreCase(po.getTrayState()))
                .build();
    }

    private MagazineStatusVO toMagazineVO(MagazinePO po) {
        return MagazineStatusVO.builder()
                .magazineId(po.getId())
                .columnNo(po.getColumnNo())
                .layerNo(po.getLayerNo())
                .openState(po.getOpenState())
                .slots(po.getSlots())
                .open("OPEN".equalsIgnoreCase(po.getOpenState()))
                .build();
    }

    private DiscStatusVO toDiscVO(DiscPO po) {
        return DiscStatusVO.builder()
                .discId(po.getId())
                .discCode(po.getDiscCode())
                .status(po.getStatus())
                .currentLocation(locationOf(po))
                .currentDriveId(po.getCurrentDriveId())
                .build();
    }

    /** 由写侧位置字段推导台账字符串；盘匣坐标从 magazine PO 取。 */
    private String locationOf(DiscPO po) {
        if ("IN_MAGAZINE_SLOT".equalsIgnoreCase(po.getCurrentType()) && po.getCurrentMagazineId() != null) {
            MagazinePO magazine = magazineService.getById(po.getCurrentMagazineId());
            if (magazine == null) {
                return null;
            }
            return DiscPosition.builder()
                    .column(magazine.getColumnNo())
                    .layer(magazine.getLayerNo())
                    .slot(magazine.getMagazineNo())
                    .discIndex(po.getCurrentSlotIndex() != null ? po.getCurrentSlotIndex() : 0)
                    .build()
                    .positionKey();
        }
        if ("IN_DRIVE".equalsIgnoreCase(po.getCurrentType()) && po.getCurrentDriveId() != null) {
            return "DRIVE:" + po.getCurrentDriveId();
        }
        return null;
    }

    private Integer robotZ(DevicePO po) {
        if (po.getRobotTargetDriveId() != null) {
            return AxisResolver.zFor(CarryTarget.toDrive(
                    DeviceId.builder().value(po.getId()).build(),
                    DriveId.builder().value(po.getRobotTargetDriveId()).build()));
        }
        if (po.getRobotTargetLayer() != null && po.getRobotTargetSlot() != null) {
            return AxisResolver.zFor(CarryTarget.toSlot(
                    DeviceId.builder().value(po.getId()).build(),
                    po.getRobotTargetLayer(), po.getRobotTargetSlot()));
        }
        return 0;
    }
}
