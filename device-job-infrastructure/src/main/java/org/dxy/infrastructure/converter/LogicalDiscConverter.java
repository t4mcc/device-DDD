package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.LogicalDiscFile;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.LogicalDiscFileChunkPO;
import org.dxy.type.po.LogicalDiscFilePO;
import org.dxy.type.po.LogicalDiscPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：LogicalDisc 聚合与逻辑盘持久化对象。
 */
@Component
public class LogicalDiscConverter {

    public LogicalDiscPO toPO(LogicalDisc logicalDisc) {
        return LogicalDiscPO.builder()
                .id(logicalDisc.getLogicalDiscId().value())
                .capacityBytes(logicalDisc.getCapacityBytes())
                .usedBytes(logicalDisc.getUsedBytes())
                .fileCount(logicalDisc.getFileCount())
                .status(logicalDisc.getStatus() != null ? logicalDisc.getStatus().name() : null)
                .discId(logicalDisc.getDiscId() != null ? logicalDisc.getDiscId().value() : null)
                .burnTaskId(logicalDisc.getBurnTaskId() != null ? logicalDisc.getBurnTaskId().value() : null)
                .errorCode(logicalDisc.getErrorCode())
                .errorReason(logicalDisc.getErrorReason())
                .build();
    }

    public LogicalDisc toDomain(LogicalDiscPO po) {
        if (po == null) {
            return null;
        }
        return LogicalDisc.load(
                LogicalDiscId.builder().value(po.getId()).build(),
                po.getCapacityBytes() != null ? po.getCapacityBytes() : 0L,
                po.getUsedBytes() != null ? po.getUsedBytes() : 0L,
                po.getFileCount() != null ? po.getFileCount() : 0,
                po.getStatus() != null ? LogicalDiscStatus.valueOf(po.getStatus()) : LogicalDiscStatus.OPEN,
                po.getDiscId() != null ? DiscId.builder().value(po.getDiscId()).build() : null,
                po.getBurnTaskId() != null ? TaskId.builder().value(po.getBurnTaskId()).build() : null,
                po.getErrorCode(),
                po.getErrorReason()
        );
    }

    public LogicalDiscFilePO toFilePO(LogicalDiscFile file, int sequenceNo) {
        return LogicalDiscFilePO.builder()
                .logicalDiscId(file.logicalDiscId().value())
                .fileId(file.fileId())
                .fileSize(file.fileSize())
                .filePath(file.filePath())
                .sequenceNo(sequenceNo)
                .build();
    }

    public LogicalDiscFileChunkPO toChunkPO(Long chunkId, long chunkSize, String chunkPath,
                                            Long logicalDiscFileId, int sequenceNo) {
        return LogicalDiscFileChunkPO.builder()
                .logicalDiscFileId(logicalDiscFileId)
                .chunkId(chunkId)
                .chunkSize(chunkSize)
                .chunkPath(chunkPath)
                .sequenceNo(sequenceNo)
                .build();
    }
}
