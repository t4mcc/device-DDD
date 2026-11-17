package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.List;
import java.util.Optional;

public interface FileRepository extends BaseRepository<File, FileId> {

    /** 按文件标识锁定文件行，供归档幂等检查与首次写入竞争保护使用。 */
    Optional<File> getByIdForUpdate(FileId fileId);

    List<File> listByLogicalDiscId(LogicalDiscId logicalDiscId);

    List<File> listByFileIds(List<FileId> fileIds);

    /** 按需读取文件块，文件聚合不持有可能很大的文件块列表。 */
    List<FileBlock> listBlocksByFileId(FileId fileId);

    /** 是否跨盘文件；查询跨盘关系表是否存在记录。 */
    boolean isCrossDisc(FileId fileId);

    /** 跨盘文件涉及的逻辑盘；数据库键表是跨盘关系表，块映射仍表达实际存储位置。 */
    List<LogicalDiscId> listCrossDiscLogicalDiscIds(FileId fileId);

    /** 文件首次入盘：保存文件元数据、文件块和跨盘关系。 */
    void save(File file, List<FileBlock> blocks);
}
