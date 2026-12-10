package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 移盘流程规格：一次物理移盘的光盘、设备与真实源/目标位置。
 * <p>只保存可持久化的存储位置（盘匣槽位或光驱）；启动阶段允许为空。</p>
 */
public record MoveProcessSpec(DiscId discId, DeviceId deviceId, DiscLocation source, DiscLocation target)
        implements ProcessSpec {

    @Override
    public ProcessType type() {
        return ProcessType.MOVE;
    }
}
