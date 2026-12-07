package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 刻录流程规格：一次刻录所使用的光盘、光驱与目标逻辑盘。
 */
public record BurnProcessSpec(DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId)
        implements ProcessSpec {

    @Override
    public ProcessType type() {
        return ProcessType.BURN;
    }
}
