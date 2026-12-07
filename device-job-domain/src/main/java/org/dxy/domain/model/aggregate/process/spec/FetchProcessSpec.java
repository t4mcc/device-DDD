package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 回迁流程规格：一次回迁读取所使用的光盘、光驱与逻辑盘。
 */
public record FetchProcessSpec(DiscId discId, DriveId driveId, LogicalDiscId logicalDiscId)
        implements ProcessSpec {

    @Override
    public ProcessType type() {
        return ProcessType.FETCH;
    }
}
