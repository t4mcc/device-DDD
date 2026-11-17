package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileId;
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
                .id(file.getFileId().value())
                .fileId(file.getFileId().value())
                .fileSize(file.getFileSize())
                .filePath(file.getFilePath())
                .crossDisc(file.isCrossDisc())
                .online(file.isOnline())
                .archived(file.isArchived())
                .build();
    }

    public File toDomain(LogicalDiscFilePO po) {
        if (po == null) {
            return null;
        }
        return File.load(
                FileId.builder().value(po.getFileId()).build(),
                po.getFileSize() != null ? po.getFileSize() : 0L,
                po.getFilePath(),
                po.getCrossDisc() != null && po.getCrossDisc(),
                po.getOnline() == null || po.getOnline(),
                po.getArchived() != null && po.getArchived()
        );
    }

    public LogicalDiscFileChunkPO toBlockPO(FileBlock block, Long logicalDiscFileId, int sequenceNo) {
        return LogicalDiscFileChunkPO.builder()
                .id(block.getBlockId().value())
                .logicalDiscFileId(logicalDiscFileId)
                .logicalDiscId(block.getLogicalDiscId().value())
                .chunkId(block.getBlockId().value())
                .chunkSize(block.getBlockSize().value())
                .chunkPath(block.getBlockPath())
                .allocatedSize(block.getAllocatedSize())
                .logicalOffset(block.getStartOffsetBytes())
                .sequenceNo(sequenceNo)
                .build();
    }
}
