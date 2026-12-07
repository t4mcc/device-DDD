package org.dxy.domain.model.aggregate.process.spec;

import org.dxy.domain.model.vo.ProcessType;

/**
 * 流程业务规格：描述一次流程执行的具体业务内容。
 * <p>流程类型差异只存在于规格中，通用 {@code Process} 聚合不重复声明业务字段。</p>
 */
public sealed interface ProcessSpec permits BurnProcessSpec, ScanProcessSpec, MoveProcessSpec,
        FetchProcessSpec, FlipProcessSpec {

    /**
     * 流程类型。
     *
     * @return 类型
     */
    ProcessType type();
}
