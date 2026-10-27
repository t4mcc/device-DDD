package org.dxy.domain.model.aggregate;

import java.util.List;

/**
 * 设备建档计划：领域工厂产出的待持久化聚合集合。
 * <p>设备名称只是展示元数据，不进入 {@link Device} 聚合。</p>
 */
public record DeviceComposition(
        Device device,
        List<Drive> drives,
        List<Magazine> magazines,
        List<Disc> discs,
        String deviceName
) {
}
