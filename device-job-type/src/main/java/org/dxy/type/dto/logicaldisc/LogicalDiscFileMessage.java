package org.dxy.type.dto.logicaldisc;

import java.util.List;

/**
 * 外部 MQ 待刻录文件消息。
 * <p>文件天然属于某个桶，桶再决定策略，因此消息只携带 {@code bucketName}。</p>
 */
public record LogicalDiscFileMessage(
        String bucketName,
        Long fileId,
        long fileSize,
        String filePath,
        List<LogicalDiscFileChunkMessage> chunks
) {
}
