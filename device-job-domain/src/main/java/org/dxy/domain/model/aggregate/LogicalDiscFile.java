package org.dxy.domain.model.aggregate;

import org.dxy.domain.model.vo.LogicalDiscChunk;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 逻辑盘文件：文件清单和文件块清单不可变，归属于一个逻辑盘。
 */
public record LogicalDiscFile(
        LogicalDiscId logicalDiscId,
        Long fileId,
        long fileSize,
        String filePath,
        List<LogicalDiscChunk> chunks
) {

    public LogicalDiscFile {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (fileId == null) {
            throw new IllegalArgumentException("文件ID不能为空");
        }
        if (fileSize <= 0) {
            throw new IllegalArgumentException("文件大小必须大于0: " + fileId);
        }
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("文件路径不能为空: " + fileId);
        }
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException("文件块列表不能为空: " + fileId);
        }
        chunks = List.copyOf(chunks);
        Set<Long> chunkIds = new HashSet<>();
        long total = 0L;
        for (LogicalDiscChunk chunk : chunks) {
            if (!chunkIds.add(chunk.chunkId())) {
                throw new IllegalArgumentException("文件块ID重复: " + chunk.chunkId());
            }
            try {
                total = Math.addExact(total, chunk.chunkSize());
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException("文件块大小总和溢出: " + fileId, ex);
            }
        }
        if (total != fileSize) {
            throw new IllegalArgumentException("文件块大小之和与文件大小不一致: " + fileId);
        }
    }

    /**
     * 比较文件内容，不比较所属逻辑盘，用于 MQ 幂等判断。
     */
    public boolean sameContent(Long fileId, long fileSize, String filePath, List<LogicalDiscChunk> chunks) {
        return java.util.Objects.equals(this.fileId, fileId)
                && this.fileSize == fileSize
                && java.util.Objects.equals(this.filePath, filePath)
                && java.util.Objects.equals(this.chunks, chunks);
    }

    public int chunkCount() {
        return chunks.size();
    }
}
