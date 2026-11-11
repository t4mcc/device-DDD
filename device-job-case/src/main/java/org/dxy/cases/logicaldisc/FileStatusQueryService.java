package org.dxy.cases.logicaldisc;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.type.vo.FileStatusVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文件归档状态只读查询：不改变状态，不触发任务。
 */
@Component
@RequiredArgsConstructor
public class FileStatusQueryService {

    private final FileRepository fileRepository;

    public FileStatusVO getById(Long fileId) {
        if (fileId == null) {
            return null;
        }
        return fileRepository.findById(FileId.builder().value(fileId).build())
                .map(this::toVO)
                .orElse(null);
    }

    private FileStatusVO toVO(File file) {
        List<Long> logicalDiscIds = fileRepository.findBlocksByFileId(file.getFileId()).stream()
                .map(FileBlock::getLogicalDiscId)
                .filter(java.util.Objects::nonNull)
                .map(LogicalDiscId::value)
                .distinct()
                .toList();
        return FileStatusVO.builder()
                .fileId(file.getFileId().value())
                .logicalDiscIds(logicalDiscIds)
                .fileSize(file.getFileSize())
                .filePath(file.getFilePath())
                .crossDisc(file.isCrossDisc())
                .online(file.isOnline())
                .archived(file.isArchived())
                .build();
    }
}
