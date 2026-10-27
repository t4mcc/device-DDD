package org.dxy.domain.model;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;

import java.util.List;

/**
 * 设备建档计划：领域工厂产出的待持久化聚合集合。
 * <p>只表达型号决定的结构；设备名称属于应用层展示元数据，不放在这里。</p>
 */
public record DeviceComposition(
        Device device,
        List<Drive> drives,
        List<Magazine> magazines,
        List<Disc> discs
) {
}
