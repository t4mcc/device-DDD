package org.dxy.domain.model.entity;

import lombok.Getter;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.Objects;

/**
 * 实体：文件块。
 * 刻录的最小业务对象不是 File，而是 FileBlock。真正提交给底层刻录引擎的是一个个文件块，每个文件块必须明确知道自己应该写入逻辑盘的哪个位置。
 * <p>{@code blockId} 是文件块身份；{@code allocatedSize} 和 {@code logicalOffset} 在入盘分配时由
 * {@code LogicalDiscAllocationService} 写入。</p>
 */
@Getter
public class FileBlock {

    /** 文件块ID（身份） */
    private final FileBlockId blockId;
    /** 所属逻辑盘；入盘分配前为空 */
    private LogicalDiscId logicalDiscId;
    /** 所属文件 */
    private final FileId fileId;
    /** 原始有效数据大小（字节） */
    private final long blockSize;
    /** 文件块路径 */
    private final String blockPath;
    /** 逻辑盘实际占用空间（字节，64KB 对齐） */
    private Long allocatedSize;
    /** 逻辑盘起始地址 */
    private Long logicalOffset;

    public FileBlock(FileBlockId blockId, LogicalDiscId logicalDiscId, FileId fileId,
                     long blockSize, String blockPath, Long allocatedSize, Long logicalOffset) {
        if (blockId == null || blockId.value() == null) {
            throw new IllegalArgumentException("文件块ID不能为空");
        }
        if (fileId == null) {
            throw new IllegalArgumentException("文件ID不能为空: " + blockId.value());
        }
        if (blockSize <= 0) {
            throw new IllegalArgumentException("文件块大小必须大于0: " + blockId.value());
        }
        if (blockPath == null || blockPath.isBlank()) {
            throw new IllegalArgumentException("文件块路径不能为空: " + blockId.value());
        }
        if ((allocatedSize == null) != (logicalOffset == null)) {
            throw new IllegalArgumentException("分配空间和逻辑盘地址必须同时存在: " + blockId.value());
        }
        if (logicalDiscId == null && allocatedSize != null) {
            throw new IllegalArgumentException("未分配逻辑盘的文件块不能带地址: " + blockId.value());
        }
        validateAllocation(blockId, blockSize, allocatedSize, logicalOffset);
        this.blockId = blockId;
        this.logicalDiscId = logicalDiscId;
        this.fileId = fileId;
        this.blockSize = blockSize;
        this.blockPath = blockPath;
        this.allocatedSize = allocatedSize;
        this.logicalOffset = logicalOffset;
    }

    /** 把文件块分配到逻辑盘，并写入起始地址和实际占用空间。 */
    public void assignAllocation(LogicalDiscId logicalDiscId, long logicalOffset, long allocatedSize) {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空: " + blockId.value());
        }
        if (this.logicalDiscId != null && !this.logicalDiscId.equals(logicalDiscId)) {
            throw new DomainException("文件块已分配到其他逻辑盘: " + blockId.value());
        }
        validateAllocation(blockId, blockSize, allocatedSize, logicalOffset);
        this.logicalDiscId = logicalDiscId;
        this.logicalOffset = logicalOffset;
        this.allocatedSize = allocatedSize;
    }

    /** 文件块结束地址，也是下一个文件块的起始地址。 */
    public long nextOffset() {
        if (logicalOffset == null || allocatedSize == null) {
            throw new DomainException("文件块尚未分配逻辑盘地址: " + blockId.value());
        }
        return Math.addExact(logicalOffset, allocatedSize);
    }

    /** 比较文件块内容，不比较身份、归属和分配结果。 */
    public boolean sameContent(long blockSize, String blockPath) {
        return this.blockSize == blockSize && Objects.equals(this.blockPath, blockPath);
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

    private static void validateAllocation(FileBlockId blockId, long blockSize,
                                           Long allocatedSize, Long logicalOffset) {
        if (allocatedSize != null && allocatedSize < blockSize) {
            throw new IllegalArgumentException("分配空间不能小于文件块大小: " + blockId.value());
        }
        if (logicalOffset != null && logicalOffset < 0) {
            throw new IllegalArgumentException("逻辑盘起始地址不能小于0: " + blockId.value());
        }
    }
}
