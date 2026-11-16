package org.dxy.domain.model.entity;

import lombok.AccessLevel;
import lombok.Getter;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.BlockLocation;
import org.dxy.domain.model.vo.BlockSize;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.Objects;

/**
 * 实体：文件块。
 * 刻录的最小业务对象不是 File，而是 FileBlock。真正提交给底层刻录引擎的是一个个文件块，每个文件块必须明确知道自己应该写入逻辑盘的哪个位置。
 * <p>{@code blockId} 是文件块身份；{@code BlockSize} 保存原始数据大小并推导 64KB 对齐占用空间；
 * {@code BlockLocation} 在入盘分配时写入所属逻辑盘和起始地址。</p>
 */
@Getter
public class FileBlock {

    /** 单个文件块的业务上限：8MB。 */
    private static final long MAX_BLOCK_BYTES = 8L * 1024 * 1024;

    /** 文件块ID（身份） */
    private final FileBlockId blockId;
    /** 文件块在逻辑盘中的位置；入盘分配前为空 */
    @Getter(AccessLevel.NONE)
    private BlockLocation location;
    /** 所属文件 */
    private final FileId fileId;
    /** 原始有效数据大小 */
    private final BlockSize blockSize;
    /** 文件块路径 */
    private final String blockPath;

    public FileBlock(FileBlockId blockId, BlockLocation location, FileId fileId,
                     BlockSize blockSize, String blockPath) {
        if (blockId == null || blockId.value() == null) {
            throw new IllegalArgumentException("文件块ID不能为空");
        }
        if (fileId == null) {
            throw new IllegalArgumentException("文件ID不能为空: " + blockId.value());
        }
        if (blockSize == null) {
            throw new IllegalArgumentException("文件块大小不能为空: " + blockId.value());
        }
        if (blockSize.value() > MAX_BLOCK_BYTES) {
            throw new IllegalArgumentException("文件块大小不能超过8MB: " + blockId.value());
        }
        if (blockPath == null || blockPath.isBlank()) {
            throw new IllegalArgumentException("文件块路径不能为空: " + blockId.value());
        }
        this.blockId = blockId;
        this.location = location;
        this.fileId = fileId;
        this.blockSize = blockSize;
        this.blockPath = blockPath;
    }

    /** 把文件块分配到逻辑盘位置。 */
    public void assignTo(BlockLocation location) {
        if (location == null) {
            throw new IllegalArgumentException("文件块位置不能为空: " + blockId.value());
        }
        if (this.location != null && !this.location.equals(location)) {
            throw new DomainException("文件块已分配到其他逻辑盘位置: " + blockId.value());
        }
        this.location = location;
    }

    /** 所属逻辑盘；未分配时为空。 */
    public LogicalDiscId getLogicalDiscId() {
        return location != null ? location.logicalDiscId() : null;
    }

    /** 文件块在逻辑盘中的起始偏移；未分配时为空。 */
    public Long getStartOffsetBytes() {
        return location != null ? location.startOffsetBytes() : null;
    }

    /** 逻辑盘实际占用空间；未分配位置时为空。 */
    public Long getAllocatedSize() {
        return location == null ? null : blockSize.allocatedBytes();
    }

    /** 文件块结束地址，也是下一个文件块的起始地址。 */
    public long nextOffset() {
        if (location == null) {
            throw new DomainException("文件块尚未分配逻辑盘地址: " + blockId.value());
        }
        return Math.addExact(location.startOffsetBytes(), blockSize.allocatedBytes());
    }

    /** 比较文件块内容，不比较身份、归属和分配结果。 */
    public boolean sameContent(long blockSize, String blockPath) {
        return this.blockSize.value() == blockSize && Objects.equals(this.blockPath, blockPath);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FileBlock other)) {
            return false;
        }
        return Objects.equals(blockId, other.blockId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(blockId);
    }
}
