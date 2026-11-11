package org.dxy.type.dto.logicaldisc;

/**
 * 文件块消息。
 */
public record FileBlockDto(
        Long chunkId,
        long chunkSize,
        String chunkPath
) {
}
