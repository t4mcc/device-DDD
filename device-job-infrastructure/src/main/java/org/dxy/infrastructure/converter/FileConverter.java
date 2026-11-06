package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.type.po.LogicalDiscFilePO;
import org.springframework.stereotype.Component;

/**
 * 转换器：File 聚合与 logical_disc_file 持久化对象。
 */
@Component
public class FileConverter {

    public LogicalDiscFilePO toPO(File file) {
        return LogicalDiscFilePO.builder()
                .logicalDiscId(file.getLogicalDiscId().value())
                .fileId(file.getFileId().value())
                .fileSize(file.getFileSize())
                .filePath(file.getFilePath())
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
                LogicalDiscId.builder().value(po.getLogicalDiscId()).build(),
                po.getFileSize() != null ? po.getFileSize() : 0L,
                po.getFilePath(),
                po.getOnline() == null || po.getOnline(),
                po.getArchived() != null && po.getArchived()
        );
    }
}
