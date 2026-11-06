package org.dxy.type.vo;

import lombok.Builder;

/**
 * 文件归档状态只读视图。
 */
@Builder
public record FileStatusVO(
        Long fileId,
        Long logicalDiscId,
        long fileSize,
        String filePath,
        boolean online,
        boolean archived
) {
}
