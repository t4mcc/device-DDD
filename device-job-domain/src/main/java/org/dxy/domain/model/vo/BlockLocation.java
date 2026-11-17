package org.dxy.domain.model.vo;

import lombok.Builder;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 值对象：文件块在逻辑盘中的位置。
 * <p>由“所属逻辑盘 + 起始地址”组成，表达文件块被分配到哪张逻辑盘、从哪个地址开始写入。
 * 未分配时 FileBlock 不持有该值对象。</p>
 */
@Builder
public record BlockLocation(
        /** 所属逻辑盘 */
        LogicalDiscId logicalDiscId,
        /**
         * 文件块在逻辑盘中的起始偏移（字节），分配产生的地址按 64 KiB 对齐。
         * <p>等于分配前 {@code LogicalDisc.usedBytes}；分配完成后逻辑盘 usedBytes
         * 再累加该文件块的 {@code allocatedSize}。</p>
         */
        long startOffsetBytes
) {

    /**
     * 校验位置合法性：逻辑盘必填，起始偏移不能为负。
     */
    public BlockLocation {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (startOffsetBytes < 0) {
            throw new IllegalArgumentException("逻辑盘起始偏移不能小于0");
        }
    }

    /**
     * 创建文件块位置。
     *
     * @param logicalDiscId   所属逻辑盘
     * @param startOffsetBytes 文件块在逻辑盘中的起始偏移（字节）
     */
    public static BlockLocation of(LogicalDiscId logicalDiscId, long startOffsetBytes) {
        return BlockLocation.builder()
                .logicalDiscId(logicalDiscId)
                .startOffsetBytes(startOffsetBytes)
                .build();
    }
}
