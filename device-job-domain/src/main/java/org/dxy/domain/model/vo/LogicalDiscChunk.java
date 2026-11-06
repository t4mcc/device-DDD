package org.dxy.domain.model.vo;

/**
 * 逻辑盘文件块：外部系统已切分好的文件片段元数据。
 */
public record LogicalDiscChunk(
        Long chunkId,
        long chunkSize,
        String chunkPath
) {

    public LogicalDiscChunk {
        if (chunkId == null) {
            throw new IllegalArgumentException("文件块ID不能为空");
        }
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("文件块大小必须大于0: " + chunkId);
        }
        if (chunkPath == null || chunkPath.isBlank()) {
            throw new IllegalArgumentException("文件块路径不能为空: " + chunkId);
        }
    }
}
