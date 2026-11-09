package org.dxy.type.vo;

import lombok.Builder;

/**
 * 文件桶只读视图。
 */
@Builder
public record BucketVO(
        Long bucketId,
        String bucketName,
        Long strategyId
) {
}
