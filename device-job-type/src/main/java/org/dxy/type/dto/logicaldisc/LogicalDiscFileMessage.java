package org.dxy.type.dto.logicaldisc;

import java.util.List;

/**
 * 外部 MQ 待刻录文件消息。
 */
public record LogicalDiscFileMessage(
        Long strategyId,
        Long fileId,
        long fileSize,
        String filePath,
        List<LogicalDiscFileChunkMessage> chunks
) {
}
