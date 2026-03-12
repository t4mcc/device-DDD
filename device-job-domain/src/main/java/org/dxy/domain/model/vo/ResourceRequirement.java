package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.ResourceId;
import org.dxy.type.constant.ResourceType;

public record ResourceRequirement(

        /**
         * 资源类型
         * 例如：光驱、光盘、机械手
         */
        ResourceType resourceType,

        /**
         * 需要的资源数量
         * 通常为 1，但为未来扩展（如多光驱并行任务）预留
         */
        int requiredCount,

        /**
         * 是否要求光盘为空白盘
         * 仅在 resourceType == DISC 时生效，其余资源类型可忽略
         */
        boolean blankDisc,

        /**
         * 指定资源 ID
         * 当不为空时，表示任务必须使用该指定资源（如指定某张光盘刻录）
         * 为空时表示由调度器自动选择符合条件的资源
         */
        ResourceId specifiedResourceId
) {
}
