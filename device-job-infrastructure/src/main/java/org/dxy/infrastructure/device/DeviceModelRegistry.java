package org.dxy.infrastructure.device;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.DeviceLayout;
import org.springframework.stereotype.Component;

/**
 * 设备型号 → 默认配置。
 * <p>当前只做一个型号的默认配置（PLC 上报的型号）；新增型号在此登记即可。</p>
 */
@Slf4j
@Component
public class DeviceModelRegistry {

    /** 当前唯一支持的型号（与 DefaultDeviceOperator 桩返回一致） */
    private static final String SUPPORTED_MODEL = "CDL-600";

    /** 该型号默认配置：6 列 × 15 层 × 5 盘匣 × 12 盘、4 光驱 */
    private static final DeviceLayout DEFAULT_LAYOUT = DeviceLayout.standard();

    /**
     * 解析型号对应配置。
     *
     * @throws IllegalArgumentException 型号为空或不支持
     */
    public DeviceLayout resolve(String model) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("PLC 未返回设备型号，无法建立设备档案");
        }
        if (!SUPPORTED_MODEL.equals(model.trim())) {
            throw new IllegalArgumentException("不支持的设备型号: " + model + "（当前仅支持 " + SUPPORTED_MODEL + "）");
        }
        log.info("[型号配置] model={} -> layout={}", model, DEFAULT_LAYOUT);
        return DEFAULT_LAYOUT;
    }
}
