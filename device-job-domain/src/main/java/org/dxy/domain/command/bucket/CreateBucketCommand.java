package org.dxy.domain.command.bucket;

import lombok.Builder;
import org.dxy.domain.command.Command;

/**
 * 创建文件桶命令。桶名创建后不可修改。
 */
@Builder
public record CreateBucketCommand(
        String bucketName
) implements Command {
}
