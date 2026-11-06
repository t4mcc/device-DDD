package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.List;
import java.util.Optional;

public interface FileRepository {

    Optional<File> findById(FileId fileId);

    List<File> findByLogicalDiscId(LogicalDiscId logicalDiscId);

    List<File> findByFileIds(List<FileId> fileIds);

    void save(File file);
}
