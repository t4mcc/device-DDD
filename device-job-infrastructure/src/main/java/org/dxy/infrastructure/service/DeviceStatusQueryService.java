package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.service.DeviceService;
import org.dxy.infrastructure.dao.service.DiscLocationViewService;
import org.dxy.infrastructure.dao.service.DriveLedgerViewService;
import org.dxy.infrastructure.dao.service.MagazineViewService;
import org.dxy.infrastructure.dao.service.RobotArmViewService;
import org.dxy.type.po.DevicePO;
import org.dxy.type.po.DiscLocationViewPO;
import org.dxy.type.po.DriveLedgerViewPO;
import org.dxy.type.po.MagazineViewPO;
import org.dxy.type.po.RobotArmViewPO;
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
 * 设备状态查询服务（只读）。
 * <p>设备/转筒读聚合表 device（权威状态），其余读读模型视图台账；
 * 数据访问统一经由 MyBatis-Plus Service（不用 Mapper）。</p>
 */
@Service
@RequiredArgsConstructor
public class DeviceStatusQueryService {

    private final DeviceService deviceService;
    private final DriveLedgerViewService driveLedgerViewService;
    private final RobotArmViewService robotArmViewService;
    private final MagazineViewService magazineViewService;
    private final DiscLocationViewService discLocationViewService;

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
        LambdaQueryWrapper<DriveLedgerViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DriveLedgerViewPO::getDeviceId, deviceId);
        return driveLedgerViewService.list(wrapper).stream()
                .map(this::toDriveVO)
                .toList();
    }

    public List<RobotStatusVO> getRobots(Long deviceId) {
        return robotArmViewService.list().stream()
                .map(this::toRobotVO)
                .toList();
    }

    public List<MagazineStatusVO> getMagazines(Long deviceId) {
        return magazineViewService.list().stream()
                .map(this::toMagazineVO)
                .toList();
    }

    public List<DiscStatusVO> getDiscs(Long deviceId) {
        LambdaQueryWrapper<DiscLocationViewPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DiscLocationViewPO::getDeviceId, deviceId);
        return discLocationViewService.list(wrapper).stream()
                .map(this::toDiscVO)
                .toList();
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

    private DriveStatusVO toDriveVO(DriveLedgerViewPO po) {
        return DriveStatusVO.builder()
                .deviceId(po.getDeviceId())
                .driveId(po.getDriveId())
                .status(po.getStatus())
                .currentDiscId(po.getCurrentDiscId())
                .trayState(po.getTrayState())
                .trayOpen("EJECTED".equalsIgnoreCase(po.getTrayState()))
                .build();
    }

    private RobotStatusVO toRobotVO(RobotArmViewPO po) {
        return RobotStatusVO.builder()
                .deviceId(po.getDeviceId())
                .status(po.getStatus())
                .carryingDiscId(po.getCarryingDiscId())
                .zPosition(po.getZPosition())
                .build();
    }

    private MagazineStatusVO toMagazineVO(MagazineViewPO po) {
        return MagazineStatusVO.builder()
                .magazineId(po.getMagazineId())
                .columnNo(po.getColumnNo())
                .layerNo(po.getLayerNo())
                .openState(po.getOpenState())
                .slots(po.getSlots())
                .open("OPEN".equalsIgnoreCase(po.getOpenState()))
                .build();
    }

    private DiscStatusVO toDiscVO(DiscLocationViewPO po) {
        return DiscStatusVO.builder()
                .discId(po.getDiscId())
                .discCode(po.getDiscCode())
                .status(po.getStatus())
                .currentLocation(po.getCurrentLocation())
                .currentDriveId(po.getCurrentDriveId())
                .build();
    }
}
