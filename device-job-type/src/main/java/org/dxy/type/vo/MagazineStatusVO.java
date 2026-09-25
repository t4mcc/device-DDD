package org.dxy.type.vo;

import lombok.Builder;

/** 盘匣状态视图 */
@Builder
public record MagazineStatusVO(
        /** 盘匣ID */
        Long magazineId,
        /** 列号（1 基） */
        Integer columnNo,
        /** 层号（1 基） */
        Integer layerNo,
        /** 开合状态：OPEN / CLOSED */
        String openState,
        /** 槽位占用（"槽位:盘片ID" 列表） */
        String slots,
        /** 是否已拉开（后端判定，前端直接据此执行开合动作） */
        Boolean open
) {
}
