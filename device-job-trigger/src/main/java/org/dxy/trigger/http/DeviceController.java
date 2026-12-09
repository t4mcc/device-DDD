package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.CreateDeviceUseCase;
import org.dxy.cases.port.in.command.ConfirmDiscMediaUseCase;
import org.dxy.cases.port.in.command.DeleteDeviceUseCase;
import org.dxy.cases.port.in.command.SetDeviceActivatedUseCase;
import org.dxy.domain.command.device.CreateDeviceCommand;
import org.dxy.domain.command.device.SetDeviceActivatedCommand;
import org.dxy.domain.command.disc.ConfirmDiscMediaCommand;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSideStatus;
import org.dxy.domain.model.vo.DiscStatus;
import org.dxy.domain.model.vo.SideType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.dto.device.ActivateDeviceRequest;
import org.dxy.type.dto.device.CreateDeviceRequest;
import org.dxy.type.dto.device.ConfirmDiscMediaRequest;
import org.dxy.type.dto.device.DeviceQueryRequest;
import org.dxy.type.vo.DeviceVO;
import org.dxy.type.vo.DiscVO;
import org.dxy.type.vo.DeviceSummaryVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 设备列表、添加、删除与激活。设备控制动作统一走任务接口。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceController {

    private final CreateDeviceUseCase createDeviceUseCase;
    private final DeleteDeviceUseCase deleteDeviceUseCase;
    private final SetDeviceActivatedUseCase setDeviceActivatedUseCase;
    private final ConfirmDiscMediaUseCase confirmDiscMediaUseCase;
    private final DeviceStatusQueryService queryService;

    /** 设备列表/Tab：只返回设备摘要。 */
    @GetMapping
    public R<List<DeviceSummaryVO>> list() {
        return R.ok(queryService.getSummaries());
    }

    /** 按 ID 查询完整设备详情。 */
    @GetMapping("/{deviceId}")
    public R<DeviceVO> detail(@PathVariable Long deviceId) {
        DeviceVO status = queryService.getStatus(deviceId);
        return status == null ? R.fail("设备不存在: " + deviceId) : R.ok(status);
    }

    /** 设备光盘台账。 */
    @PostMapping("/query/discs")
    public R<List<DiscVO>> discs(@RequestBody DeviceQueryRequest request) {
        if (request == null || request.deviceId() == null) {
            return R.ok(List.of());
        }
        return R.ok(queryService.getDiscs(request.deviceId()));
    }

    /** 添加设备：设备 ID 已存在则失败。 */
    @PostMapping
    public R<Void> create(@RequestBody CreateDeviceRequest request) {
        log.info("[添加设备] 请求={}", request);
        try {
            DeviceId id = createDeviceUseCase.execute(CreateDeviceCommand.builder()
                    .deviceName(request.deviceName())
                    .ip(request.ip())
                    .port(request.port())
                    .build());
            log.info("[添加设备] 完成 | 设备ID={}", id.value());
            return R.ok();
        } catch (Exception e) {
            log.error("[添加设备] 失败 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    /** 删除设备：忙碌或持锁时拒绝。 */
    @DeleteMapping("/{deviceId}")
    public R<Void> delete(@PathVariable Long deviceId) {
        log.info("[删除设备] 请求={}", deviceId);
        try {
            deleteDeviceUseCase.execute(DeviceId.builder().value(deviceId).build());
            return R.ok();
        } catch (Exception e) {
            log.error("[删除设备] 失败 | 设备ID={}", deviceId, e);
            return R.fail(e.getMessage());
        }
    }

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

    /** 批量人工确认光盘型号和介质生命周期。 */
    @PostMapping("/discs/confirm-media")
    public R<Void> confirmDiscMedia(@RequestBody ConfirmDiscMediaRequest request) {
        log.info("[批量确认光盘介质] 请求={}", request);
        try {
            confirmDiscMediaUseCase.execute(ConfirmDiscMediaCommand.builder()
                    .discIds(request.discIds() == null ? null : request.discIds().stream()
                            .map(value -> DiscId.builder().value(value).build()).toList())
                    .model(DiscModel.fromModel(request.model()))
                    .status(parseDiscSideStatus(request.status()))
                    .side(parseSideType(request.side()))
                    .build());
            return R.ok();
        } catch (Exception e) {
            log.error("[批量确认光盘介质] 失败 | 请求={}", request, e);
            return R.fail(e.getMessage());
        }
    }

    private DiscSideStatus parseDiscSideStatus(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("介质状态不能为空");
        }
        String normalized = value.trim().toUpperCase();
        try {
            return DiscSideStatus.valueOf(normalized);
        } catch (IllegalArgumentException ignored) {
            try {
                DiscSideStatus mapped = DiscStatus.valueOf(normalized).toSideStatus();
                if (mapped != null) {
                    return mapped;
                }
            } catch (IllegalArgumentException ignoredAgain) {
                // 继续抛出统一错误
            }
            throw new IllegalArgumentException("不支持的介质状态: " + value);
        }
    }

    private SideType parseSideType(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return SideType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的盘面: " + value);
        }
    }
}
