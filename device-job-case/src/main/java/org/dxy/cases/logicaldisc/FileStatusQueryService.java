package org.dxy.cases.logicaldisc;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.type.vo.FileStatusVO;
import org.springframework.stereotype.Component;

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
        return FileStatusVO.builder()
                .fileId(file.getFileId().value())
                .logicalDiscId(file.getLogicalDiscId().value())
                .fileSize(file.getFileSize())
                .filePath(file.getFilePath())
                .online(file.isOnline())
                .archived(file.isArchived())
                .build();
    }
}
