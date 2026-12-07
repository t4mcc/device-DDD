package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 移盘流程规格：一次物理移盘的光盘、设备与源/目标位置。
 * <p>启动阶段位置可能尚未解析，允许为空；执行阶段再由编排层补齐。</p>
 */
public record MoveProcessSpec(DiscId discId, DeviceId deviceId, String sourceLocation, String targetLocation)
        implements ProcessSpec {

    @Override
    public ProcessType type() {
        return ProcessType.MOVE;
    }
}
