package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.type.po.LogicalDiscFileChunkPO;
import org.dxy.type.po.LogicalDiscFilePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：File / FileBlock 与 logical_disc_file / logical_disc_file_chunk 持久化对象。
 */
@Component
public class FileConverter {

    public LogicalDiscFilePO toPO(File file) {
        return LogicalDiscFilePO.builder()
                .logicalDiscId(file.getLogicalDiscId().value())
                .fileId(file.getFileId().value())
                .fileSize(file.getFileSize())
                .filePath(file.getFilePath())
                .sequenceNo(file.getSequenceNo())
                .online(file.isOnline())
                .archived(file.isArchived())
                .cleanupRequested(file.isCleanupRequested())
                .build();
    }

    public File toDomain(LogicalDiscFilePO po) {
        if (po == null) {
            return null;
        }
        return File.load(
                FileId.builder().value(po.getFileId()).build(),
                LogicalDiscId.builder().value(po.getLogicalDiscId()).build(),
                po.getFileSize() != null ? po.getFileSize() : 0L,
                po.getFilePath(),
                po.getSequenceNo() != null ? po.getSequenceNo() : 1,
                po.getOnline() == null || po.getOnline(),
                po.getArchived() != null && po.getArchived(),
                po.getCleanupRequested() != null && po.getCleanupRequested()
        );
    }

    public LogicalDiscFileChunkPO toBlockPO(FileBlock block, Long logicalDiscFileId, int sequenceNo) {
        return LogicalDiscFileChunkPO.builder()
                .logicalDiscFileId(logicalDiscFileId)
                .chunkId(block.getBlockId().value())
                .chunkSize(block.getBlockSize())
                .chunkPath(block.getBlockPath())
                .allocatedSize(block.getAllocatedSize())
                .logicalOffset(block.getLogicalOffset())
                .sequenceNo(sequenceNo)
                .build();
    }
}
