package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.infrastructure.service.DeviceStatusQueryService;
import org.dxy.type.dto.device.DeviceQueryRequest;
import org.dxy.type.vo.DeviceStatusVO;
import org.dxy.type.vo.DiscStatusVO;
import org.dxy.type.vo.DriveStatusVO;
import org.dxy.type.vo.DrumStatusVO;
import org.dxy.type.vo.MagazineStatusVO;
import org.dxy.type.vo.R;
import org.dxy.type.vo.RobotStatusVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 设备状态查询接口（只读，无副作用）。
 * <p>沿用统一约定：POST + {@code @RequestBody}（设备ID 放请求体）。
 * 因前端会定时轮询，日志用 debug 级别，避免刷屏。</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices/query")
public class DeviceQueryController {

    private final DeviceStatusQueryService queryService;

    /** 设备综合状态 */
    @PostMapping("/status")
    public R<DeviceStatusVO> status(@RequestBody DeviceQueryRequest request) {
        log.debug("[设备查询] 综合状态 | 请求={}", request);
        return R.ok(queryService.getStatus(request.deviceId()));
    }

    /** 转筒状态（当前对位列） */
    @PostMapping("/drum")
    public R<DrumStatusVO> drum(@RequestBody DeviceQueryRequest request) {
        log.debug("[设备查询] 转筒状态 | 请求={}", request);
        return R.ok(queryService.getDrum(request.deviceId()));
    }

    /** 光驱台账 */
    @PostMapping("/drives")
    public R<List<DriveStatusVO>> drives(@RequestBody DeviceQueryRequest request) {
        log.debug("[设备查询] 光驱台账 | 请求={}", request);
        return R.ok(queryService.getDrives(request.deviceId()));
    }

    /** 机械手台账 */
    @PostMapping("/robots")
    public R<List<RobotStatusVO>> robots(@RequestBody DeviceQueryRequest request) {
        log.debug("[设备查询] 机械手台账 | 请求={}", request);
        return R.ok(queryService.getRobots(request.deviceId()));
    }

    /** 盘匣台账 */
    @PostMapping("/magazines")
    public R<List<MagazineStatusVO>> magazines(@RequestBody DeviceQueryRequest request) {
        log.debug("[设备查询] 盘匣台账 | 请求={}", request);
        return R.ok(queryService.getMagazines(request.deviceId()));
    }

    /** 光盘台账 */
    @PostMapping("/discs")
    public R<List<DiscStatusVO>> discs(@RequestBody DeviceQueryRequest request) {
        log.debug("[设备查询] 光盘台账 | 请求={}", request);
        return R.ok(queryService.getDiscs(request.deviceId()));
    }
}
