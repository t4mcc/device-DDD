package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.List;
import java.util.Optional;

public interface FileRepository {

    Optional<File> findById(FileId fileId);

    List<File> findByLogicalDiscId(LogicalDiscId logicalDiscId);

    List<File> findByFileIds(List<FileId> fileIds);

    /** 按需读取文件块，文件聚合不持有可能很大的文件块列表。 */
    List<FileBlock> findBlocksByFileId(FileId fileId);

    /** 保存文件元数据/归档状态。 */
    void save(File file);

    /** 文件首次入盘：保存文件元数据并写入文件块。 */
    void save(File file, List<FileBlock> blocks);
}
