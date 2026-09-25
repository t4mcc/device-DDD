package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.ClearDriveFaultUseCase;
import org.dxy.cases.port.in.command.ClearRobotFaultUseCase;
import org.dxy.cases.port.in.command.CloseMagazineUseCase;
import org.dxy.cases.port.in.command.EjectTrayUseCase;
import org.dxy.cases.port.in.command.HomeDrumUseCase;
import org.dxy.cases.port.in.command.HomeRobotArmUseCase;
import org.dxy.cases.port.in.command.OpenMagazineUseCase;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.cases.port.in.command.RetractTrayUseCase;
import org.dxy.cases.port.in.command.RotateDrumUseCase;
import org.dxy.domain.command.device.HomeDrumCommand;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.command.device.RotateDrumCommand;
import org.dxy.domain.command.drive.ClearDriveFaultCommand;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.command.drive.RetractTrayCommand;
import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.domain.command.magazine.OpenMagazineCommand;
import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.type.dto.device.ClearDriveFaultRequest;
import org.dxy.type.dto.device.ClearRobotFaultRequest;
import org.dxy.type.dto.device.CloseMagazineRequest;
import org.dxy.type.dto.device.EjectTrayRequest;
import org.dxy.type.dto.device.HomeDrumRequest;
import org.dxy.type.dto.device.HomeRobotArmRequest;
import org.dxy.type.dto.device.OpenMagazineRequest;
import org.dxy.type.dto.device.RegisterDeviceRequest;
import org.dxy.type.dto.device.RetractTrayRequest;
import org.dxy.type.dto.device.RotateDrumRequest;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

/**
 * 设备直接控制（操作员 / 维护手动控制各机构）。
 * <p>统一以 {@code @RequestBody} 接收请求；request DTO 位于 device-job-type 模块。
 * 转筒旋转/归位、盘匣开合、光驱抽片弹出/收回、机械手归位、故障清除。</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceController {

    private final RegisterDeviceUseCase registerDeviceUseCase;
    private final RotateDrumUseCase rotateDrumUseCase;
    private final HomeDrumUseCase homeDrumUseCase;
    private final OpenMagazineUseCase openMagazineUseCase;
    private final CloseMagazineUseCase closeMagazineUseCase;
    private final EjectTrayUseCase ejectTrayUseCase;
    private final RetractTrayUseCase retractTrayUseCase;
    private final HomeRobotArmUseCase homeRobotArmUseCase;
    private final ClearRobotFaultUseCase clearRobotFaultUseCase;
    private final ClearDriveFaultUseCase clearDriveFaultUseCase;

    @PostMapping("/register")
    public R<Void> register(@RequestBody RegisterDeviceRequest request) {
        try {
            registerDeviceUseCase.execute(RegisterDeviceCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .ip(request.ip())
                    .port(request.port())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("register device failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 转筒旋转对位 */
    @PostMapping("/drum/rotate")
    public R<Void> rotateDrum(@RequestBody RotateDrumRequest request) {
        try {
            rotateDrumUseCase.execute(RotateDrumCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .targetColumn(request.column())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("rotate drum failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 转筒归位 */
    @PostMapping("/drum/home")
    public R<Void> homeDrum(@RequestBody HomeDrumRequest request) {
        try {
            homeDrumUseCase.execute(HomeDrumCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("home drum failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 拉开盘匣 */
    @PostMapping("/magazine/open")
    public R<Void> openMagazine(@RequestBody OpenMagazineRequest request) {
        try {
            openMagazineUseCase.execute(OpenMagazineCommand.builder()
                    .magazineId(MagazineId.builder().value(request.magazineId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("open magazine failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 关闭盘匣 */
    @PostMapping("/magazine/close")
    public R<Void> closeMagazine(@RequestBody CloseMagazineRequest request) {
        try {
            closeMagazineUseCase.execute(CloseMagazineCommand.builder()
                    .magazineId(MagazineId.builder().value(request.magazineId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("close magazine failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 弹出光驱抽片 */
    @PostMapping("/drive/tray/eject")
    public R<Void> ejectTray(@RequestBody EjectTrayRequest request) {
        try {
            ejectTrayUseCase.execute(EjectTrayCommand.builder()
                    .driveId(DriveId.builder().value(request.driveId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("eject tray failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 收回光驱抽片 */
    @PostMapping("/drive/tray/retract")
    public R<Void> retractTray(@RequestBody RetractTrayRequest request) {
        try {
            retractTrayUseCase.execute(RetractTrayCommand.builder()
                    .driveId(DriveId.builder().value(request.driveId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("retract tray failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 机械手归位 */
    @PostMapping("/robot/home")
    public R<Void> homeRobotArm(@RequestBody HomeRobotArmRequest request) {
        try {
            homeRobotArmUseCase.execute(HomeRobotArmCommand.builder()
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("home robot arm failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 清除机械手故障 */
    @PostMapping("/robot/clear-fault")
    public R<Void> clearRobotFault(@RequestBody ClearRobotFaultRequest request) {
        try {
            clearRobotFaultUseCase.execute(ClearRobotFaultCommand.builder()
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("clear robot fault failed", e);
            return R.fail(e.getMessage());
        }
    }

    /** 清除光驱故障 */
    @PostMapping("/drive/clear-fault")
    public R<Void> clearDriveFault(@RequestBody ClearDriveFaultRequest request) {
        try {
            clearDriveFaultUseCase.execute(ClearDriveFaultCommand.builder()
                    .driveId(DriveId.builder().value(request.driveId()).build())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("clear drive fault failed", e);
            return R.fail(e.getMessage());
        }
    }
}
