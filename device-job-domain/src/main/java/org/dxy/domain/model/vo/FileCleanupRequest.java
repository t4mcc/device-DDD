package org.dxy.domain.model.vo;

import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.util.List;

/**
 * 值对象：异步文件清理请求。
 */
public record FileCleanupRequest(
        StrategyId strategyId,
        LogicalDiscId logicalDiscId,
        List<FileId> fileIds,
        String requestId
) {

    public FileCleanupRequest {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("清理请求必须指定逻辑盘");
        }
        if (fileIds == null || fileIds.isEmpty()) {
            throw new IllegalArgumentException("清理请求必须指定文件");
        }
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("清理请求必须指定幂等键");
        }
        fileIds = List.copyOf(fileIds);
    }
}
