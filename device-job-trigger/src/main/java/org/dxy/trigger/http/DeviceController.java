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
import org.dxy.cases.port.in.command.PickDiscManualUseCase;
import org.dxy.cases.port.in.command.PlaceDiscManualUseCase;
import org.dxy.cases.port.in.command.RegisterDeviceUseCase;
import org.dxy.cases.port.in.command.RetractTrayUseCase;
import org.dxy.cases.port.in.command.RotateDrumUseCase;
import org.dxy.cases.port.in.command.SetDeviceActivatedUseCase;
import org.dxy.cases.port.in.command.MoveRobotArmUseCase;
import org.dxy.domain.command.device.HomeDrumCommand;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.command.device.RotateDrumCommand;
import org.dxy.domain.command.device.SetDeviceActivatedCommand;
import org.dxy.domain.command.drive.ClearDriveFaultCommand;
import org.dxy.domain.command.drive.EjectTrayCommand;
import org.dxy.domain.command.drive.RetractTrayCommand;
import org.dxy.domain.command.magazine.CloseMagazineCommand;
import org.dxy.domain.command.magazine.OpenMagazineCommand;
import org.dxy.domain.command.robot.ClearRobotFaultCommand;
import org.dxy.domain.command.robot.HomeRobotArmCommand;
import org.dxy.domain.command.robot.MoveRobotArmCommand;
import org.dxy.domain.command.robot.PickDiscManualCommand;
import org.dxy.domain.command.robot.PlaceDiscManualCommand;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.constant.LocationType;
import org.dxy.type.dto.DeviceResult;
import org.dxy.type.dto.device.ActivateDeviceRequest;
import org.dxy.type.dto.device.ClearDriveFaultRequest;
import org.dxy.type.dto.device.ClearRobotFaultRequest;
import org.dxy.type.dto.device.CloseMagazineRequest;
import org.dxy.type.dto.device.EjectTrayRequest;
import org.dxy.type.dto.device.HomeDrumRequest;
import org.dxy.type.dto.device.HomeRobotArmRequest;
import org.dxy.type.dto.device.MoveRobotArmRequest;
import org.dxy.type.dto.device.OpenMagazineRequest;
import org.dxy.type.dto.device.PickDiscRequest;
import org.dxy.type.dto.device.PlaceDiscRequest;
import org.dxy.type.dto.device.RegisterDeviceRequest;
import org.dxy.type.dto.device.RetractTrayRequest;
import org.dxy.type.dto.device.RotateDrumRequest;
import org.dxy.type.vo.DeviceStatusVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

/**
 * 设备直接控制（操作员 / 维护手动控制各机构）。
 * <p>统一以 {@code @RequestBody} 接收请求；request DTO 位于 device-job-type 模块。
 * 手动控制接口为**同步**：用例返回 {@link DeviceResult}，硬件失败时返回 {@code R.code != 0}
 * 与错误信息（此时不落库、不推事件，前端不执行动画）。</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceController {

    private final RegisterDeviceUseCase registerDeviceUseCase;
    private final SetDeviceActivatedUseCase setDeviceActivatedUseCase;
    private final RotateDrumUseCase rotateDrumUseCase;
    private final HomeDrumUseCase homeDrumUseCase;
    private final OpenMagazineUseCase openMagazineUseCase;
    private final CloseMagazineUseCase closeMagazineUseCase;
    private final EjectTrayUseCase ejectTrayUseCase;
    private final RetractTrayUseCase retractTrayUseCase;
    private final HomeRobotArmUseCase homeRobotArmUseCase;
    private final MoveRobotArmUseCase moveRobotArmUseCase;
    private final PickDiscManualUseCase pickDiscManualUseCase;
    private final PlaceDiscManualUseCase placeDiscManualUseCase;
    private final ClearRobotFaultUseCase clearRobotFaultUseCase;
    private final ClearDriveFaultUseCase clearDriveFaultUseCase;
    private final DeviceStatusQueryService queryService;

    /** 注册设备：读 PLC 型号 → 按型号默认配置建档（机械手/光驱/台账），返回完整设备信息供前端渲染 */
    @PostMapping("/register")
    public R<DeviceStatusVO> register(@RequestBody RegisterDeviceRequest request) {
        log.info("[注册设备] 请求={}", request);
        try {
            DeviceId deviceId = request.deviceId() != null
                    ? DeviceId.builder().value(request.deviceId()).build() : null;
            registerDeviceUseCase.execute(RegisterDeviceCommand.builder()
                    .deviceId(deviceId)
                    .ip(request.ip())
                    .port(request.port())
                    .build());
            Long id = deviceId != null ? deviceId.value() : 1L;
            DeviceStatusVO status = queryService.getStatus(id);
            log.info("[注册设备] 完成 | 设备ID={}", id);
            return R.ok(status);
        } catch (Exception e) {
            log.error("[注册设备] 失败 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 激活/停用设备（未激活不能下发任务） */
    @PostMapping("/activate")
    public R<Void> activate(@RequestBody ActivateDeviceRequest request) {
        log.info("[设备激活] 请求={}", request);
        try {
            setDeviceActivatedUseCase.execute(SetDeviceActivatedCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .activated(request.activated() != null && request.activated())
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("[设备激活] 失败 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 转筒旋转对位 */
    @PostMapping("/drum/rotate")
    public R<Void> rotateDrum(@RequestBody RotateDrumRequest request) {
        log.info("[转筒旋转] 请求={}", request);
        try {
            DeviceResult result = rotateDrumUseCase.execute(RotateDrumCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .targetColumn(request.column())
                    .build());
            return toResponse(result, "转筒旋转");
        } catch (Exception e) {
            log.error("[转筒旋转] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 转筒归位 */
    @PostMapping("/drum/home")
    public R<Void> homeDrum(@RequestBody HomeDrumRequest request) {
        log.info("[转筒归位] 请求={}", request);
        try {
            DeviceResult result = homeDrumUseCase.execute(HomeDrumCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .build());
            return toResponse(result, "转筒归位");
        } catch (Exception e) {
            log.error("[转筒归位] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 拉开盘匣 */
    @PostMapping("/magazine/open")
    public R<Void> openMagazine(@RequestBody OpenMagazineRequest request) {
        log.info("[拉开盘匣] 请求={}", request);
        try {
            DeviceResult result = openMagazineUseCase.execute(OpenMagazineCommand.builder()
                    .magazineId(MagazineId.builder().value(request.magazineId()).build())
                    .build());
            return toResponse(result, "拉开盘匣");
        } catch (Exception e) {
            log.error("[拉开盘匣] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 关闭盘匣 */
    @PostMapping("/magazine/close")
    public R<Void> closeMagazine(@RequestBody CloseMagazineRequest request) {
        log.info("[关闭盘匣] 请求={}", request);
        try {
            DeviceResult result = closeMagazineUseCase.execute(CloseMagazineCommand.builder()
                    .magazineId(MagazineId.builder().value(request.magazineId()).build())
                    .build());
            return toResponse(result, "关闭盘匣");
        } catch (Exception e) {
            log.error("[关闭盘匣] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 弹出光驱抽片 */
    @PostMapping("/drive/tray/eject")
    public R<Void> ejectTray(@RequestBody EjectTrayRequest request) {
        log.info("[弹出抽片] 请求={}", request);
        try {
            DeviceResult result = ejectTrayUseCase.execute(EjectTrayCommand.builder()
                    .driveId(DriveId.builder().value(request.driveId()).build())
                    .build());
            return toResponse(result, "弹出抽片");
        } catch (Exception e) {
            log.error("[弹出抽片] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 收回光驱抽片 */
    @PostMapping("/drive/tray/retract")
    public R<Void> retractTray(@RequestBody RetractTrayRequest request) {
        log.info("[收回抽片] 请求={}", request);
        try {
            DeviceResult result = retractTrayUseCase.execute(RetractTrayCommand.builder()
                    .driveId(DriveId.builder().value(request.driveId()).build())
                    .build());
            return toResponse(result, "收回抽片");
        } catch (Exception e) {
            log.error("[收回抽片] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 机械手移动到指定层（层号 1 基） */
    @PostMapping("/robot/move")
    public R<Void> moveRobotArm(@RequestBody MoveRobotArmRequest request) {
        log.info("[机械手移动] 请求={}", request);
        try {
            DeviceResult result = moveRobotArmUseCase.execute(MoveRobotArmCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .layer(request.layer())
                    .slot(request.slot())
                    .build());
            return toResponse(result, "机械手移动");
        } catch (Exception e) {
            log.error("[机械手移动] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 机械手从指定列/层抓盘（该位置首个在库光盘） */
    @PostMapping("/robot/pick")
    public R<Void> pickDisc(@RequestBody PickDiscRequest request) {
        log.info("[抓取光盘] 请求={}", request);
        try {
            DeviceResult result = pickDiscManualUseCase.execute(PickDiscManualCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .column(request.column())
                    .layer(request.layer())
                    .slot(request.slot())
                    .discIndex(request.discIndex())
                    .build());
            return toResponse(result, "抓取光盘");
        } catch (Exception e) {
            log.error("[抓取光盘] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 机械手放盘：DRIVE=交盘到光驱，SLOT=按原位归还盘匣 */
    @PostMapping("/robot/place")
    public R<Void> placeDisc(@RequestBody PlaceDiscRequest request) {
        log.info("[放置光盘] 请求={}", request);
        try {
            LocationType targetType = LocationType.valueOf(request.targetType());
            DeviceResult result = placeDiscManualUseCase.execute(PlaceDiscManualCommand.builder()
                    .deviceId(request.deviceId() != null ? DeviceId.builder().value(request.deviceId()).build() : null)
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .targetType(targetType)
                    .targetRef(targetType == LocationType.DRIVE ? request.driveId() : null)
                    .build());
            return toResponse(result, targetType == LocationType.DRIVE ? "交盘到光驱" : "归还盘匣");
        } catch (Exception e) {
            log.error("[放置光盘] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 机械手归位 */
    @PostMapping("/robot/home")
    public R<Void> homeRobotArm(@RequestBody HomeRobotArmRequest request) {
        log.info("[机械手归位] 请求={}", request);
        try {
            DeviceResult result = homeRobotArmUseCase.execute(HomeRobotArmCommand.builder()
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .build());
            return toResponse(result, "机械手归位");
        } catch (Exception e) {
            log.error("[机械手归位] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 清除机械手故障 */
    @PostMapping("/robot/clear-fault")
    public R<Void> clearRobotFault(@RequestBody ClearRobotFaultRequest request) {
        log.info("[清除机械手故障] 请求={}", request);
        try {
            DeviceResult result = clearRobotFaultUseCase.execute(ClearRobotFaultCommand.builder()
                    .robotId(RobotId.builder().value(request.robotId()).build())
                    .build());
            return toResponse(result, "清除机械手故障");
        } catch (Exception e) {
            log.error("[清除机械手故障] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 清除光驱故障 */
    @PostMapping("/drive/clear-fault")
    public R<Void> clearDriveFault(@RequestBody ClearDriveFaultRequest request) {
        log.info("[清除光驱故障] 请求={}", request);
        try {
            DeviceResult result = clearDriveFaultUseCase.execute(ClearDriveFaultCommand.builder()
                    .driveId(DriveId.builder().value(request.driveId()).build())
                    .build());
            return toResponse(result, "清除光驱故障");
        } catch (Exception e) {
            log.error("[清除光驱故障] 异常 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 用例结果 → 响应：成功 R.ok，失败 R.fail(错误信息) */
    private R<Void> toResponse(DeviceResult result, String action) {
        if (result != null && result.isSuccess()) {
            return R.ok();
        }
        String message = result != null && result.getMessage() != null ? result.getMessage() : action + "失败";
        return R.fail(message);
    }
}
