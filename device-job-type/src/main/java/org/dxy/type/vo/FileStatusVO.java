package org.dxy.type.vo;

import lombok.Builder;

import java.util.List;

/**
 * 文件归档状态只读视图。
 */
@Builder
public record FileStatusVO(
        Long fileId,
        List<Long> logicalDiscIds,
        long fileSize,
        String filePath,
        boolean crossDisc,
        boolean online,
        boolean archived
) {
}
