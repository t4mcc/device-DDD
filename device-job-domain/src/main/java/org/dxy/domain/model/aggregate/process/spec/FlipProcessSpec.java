package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 翻盘流程规格：一次翻盘操作的光盘与目标盘面。
 */
public record FlipProcessSpec(DiscId discId, String side) implements ProcessSpec {

    @Override
    public ProcessType type() {
        return ProcessType.FLIP;
    }
}
