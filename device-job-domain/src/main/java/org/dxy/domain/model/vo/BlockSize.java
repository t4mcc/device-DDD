package org.dxy.domain.model.vo;

import lombok.Builder;

/**
 * 值对象：文件块原始数据大小。
 * <p>保存文件块的有效数据大小，并负责推导逻辑盘上的 64KB 对齐占用空间。</p>
 */
@Builder
public record BlockSize(long value) {

    /** 文件块地址空间对齐粒度：64 KiB。 */
    private static final long ALLOCATION_ALIGNMENT_BYTES = 64L * 1024;

    public BlockSize {
        if (value <= 0) {
            throw new IllegalArgumentException("文件块大小必须大于0");
        }
    }

    public static BlockSize of(long value) {
        return BlockSize.builder().value(value).build();
    }

    /** 逻辑盘实际占用空间（64KB 向上对齐）。 */
    public long allocatedBytes() {
        long remainder = value % ALLOCATION_ALIGNMENT_BYTES;
        if (remainder == 0) {
            return value;
        }
        return Math.addExact(value, ALLOCATION_ALIGNMENT_BYTES - remainder);
    }
}
