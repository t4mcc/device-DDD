package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;

/**
 * 扫描流程规格：一次扫描所使用的光盘与光驱。
 */
public record ScanProcessSpec(DiscId discId, DriveId driveId) implements ProcessSpec {

    @Override
    public ProcessType type() {
        return ProcessType.SCAN;
    }
}
