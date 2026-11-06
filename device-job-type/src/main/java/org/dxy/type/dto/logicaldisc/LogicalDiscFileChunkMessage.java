package org.dxy.type.dto.logicaldisc;

/**
 * 文件块消息。
 */
public record LogicalDiscFileChunkMessage(
        Long chunkId,
        long chunkSize,
        String chunkPath
) {
}
