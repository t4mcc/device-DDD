package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.entity.FileBlock;
import org.dxy.domain.model.vo.BlockLocation;
import org.dxy.domain.model.vo.BlockSize;
import org.dxy.domain.model.vo.id.FileBlockId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.infrastructure.converter.FileConverter;
import org.dxy.infrastructure.dao.service.FileCrossDiscService;
import org.dxy.infrastructure.dao.service.LogicalDiscFileChunkService;
import org.dxy.infrastructure.dao.service.LogicalDiscFileService;
import org.dxy.type.po.FileCrossDiscPO;
import org.dxy.type.po.LogicalDiscFileChunkPO;
import org.dxy.type.po.LogicalDiscFilePO;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 仓储实现：文件元数据、归档状态、跨盘关系和文件块。
 */
@Repository
@RequiredArgsConstructor
public class FileRepositoryImpl
        extends AbstractRepository<File, FileId, LogicalDiscFilePO, LogicalDiscFileService>
        implements FileRepository {

    private final LogicalDiscFileService logicalDiscFileService;
    private final LogicalDiscFileChunkService logicalDiscFileChunkService;
    private final FileCrossDiscService fileCrossDiscService;
    private final FileConverter fileConverter;

    @Override
    protected LogicalDiscFileService service() { return logicalDiscFileService; }

    @Override
    protected LogicalDiscFilePO toPO(File file) { return fileConverter.toPO(file); }

    @Override
    protected File toDomain(LogicalDiscFilePO po) { return fileConverter.toDomain(po); }

    @Override
    protected Long toDatabaseId(FileId fileId) { return fileId.value(); }

    @Override
    public File getById(FileId fileId) {
        if (fileId == null) {
            return null;
        }
        return fileConverter.toDomain(logicalDiscFileService.getById(fileId.value()));
    }

    @Override
    public List<File> listByLogicalDiscId(LogicalDiscId logicalDiscId) {
        if (logicalDiscId == null) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscFileChunkPO> chunkWrapper = new LambdaQueryWrapper<>();
        chunkWrapper.select(LogicalDiscFileChunkPO::getLogicalDiscFileId)
                .eq(LogicalDiscFileChunkPO::getLogicalDiscId, logicalDiscId.value());
        List<Long> fileRowIds = logicalDiscFileChunkService.list(chunkWrapper).stream()
                .map(LogicalDiscFileChunkPO::getLogicalDiscFileId)
                .distinct()
                .toList();
        if (fileRowIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LogicalDiscFilePO::getId, fileRowIds).orderByAsc(LogicalDiscFilePO::getId);
        return logicalDiscFileService.list(wrapper).stream()
                .map(fileConverter::toDomain)
                .toList();
    }

    @Override
    public List<File> listByFileIds(List<FileId> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = fileIds.stream().map(FileId::value).toList();
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LogicalDiscFilePO::getFileId, ids);
        return logicalDiscFileService.list(wrapper).stream()
                .map(fileConverter::toDomain)
                .toList();
    }

    @Override
    public List<FileBlock> listBlocksByFileId(FileId fileId) {
        if (fileId == null) {
            return List.of();
        }
        return Optional.ofNullable(logicalDiscFileService.getById(fileId.value()))
                .map(this::findBlocksByFile)
                .orElse(List.of());
    }

    @Override
    public boolean isCrossDisc(FileId fileId) {
        if (fileId == null) {
            return false;
        }
        LogicalDiscFilePO po = logicalDiscFileService.getById(fileId.value());
        return po != null && Boolean.TRUE.equals(po.getCrossDisc());
    }

    @Override
    public List<LogicalDiscId> listCrossDiscLogicalDiscIds(FileId fileId) {
        if (fileId == null) {
            return List.of();
        }
        LambdaQueryWrapper<FileCrossDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FileCrossDiscPO::getFileId, fileId.value())
                .orderByAsc(FileCrossDiscPO::getLogicalDiscId);
        return fileCrossDiscService.list(wrapper).stream()
                .map(row -> LogicalDiscId.builder().value(row.getLogicalDiscId()).build())
                .toList();
    }

    @Override
    public List<File> list() {
        return logicalDiscFileService.list().stream()
                .map(fileConverter::toDomain)
                .toList();
    }

    @Override
    public long count() {
        return logicalDiscFileService.count();
    }

    @Override
    public List<File> listByIds(Collection<FileId> fileIds) {
        if (fileIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LogicalDiscFilePO::getFileId, fileIds.stream().map(FileId::value).toList());
        return logicalDiscFileService.list(wrapper).stream().map(fileConverter::toDomain).toList();
    }

    @Override
    public boolean existsById(FileId fileId) {
        if (fileId == null) {
            return false;
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFilePO::getFileId, fileId.value());
        return logicalDiscFileService.count(wrapper) > 0;
    }

    @Override
    @Transactional
    public boolean purge(FileId fileId) {
        if (fileId == null) {
            return false;
        }
        LambdaQueryWrapper<LogicalDiscFileChunkPO> chunkWrapper = new LambdaQueryWrapper<>();
        chunkWrapper.eq(LogicalDiscFileChunkPO::getLogicalDiscFileId, fileId.value());
        logicalDiscFileChunkService.remove(chunkWrapper);

        fileCrossDiscService.removePhysicallyByFileIds(List.of(fileId.value()));
        return logicalDiscFileService.removeById(fileId.value());
    }

    @Override
    @Transactional
    public boolean purgeBatch(Collection<FileId> fileIds) {
        if (fileIds.isEmpty()) {
            return true;
        }
        List<Long> domainIds = fileIds.stream().map(FileId::value).toList();
        logicalDiscFileChunkService.remove(new LambdaQueryWrapper<LogicalDiscFileChunkPO>()
                .in(LogicalDiscFileChunkPO::getLogicalDiscFileId, domainIds));
        fileCrossDiscService.removePhysicallyByFileIds(domainIds);
        return logicalDiscFileService.removeByIds(domainIds);
    }

    @Override
    public boolean saveAllocation(File file, List<FileBlock> blocks) {
        LogicalDiscFilePO saved = upsert(file);
        if (saved != null && saved.getId() != null) {
            saveBlocks(saved, blocks);
            saveCrossDiscRelations(file, blocks);
        }
        return saved != null;
    }

    /** 保存文件行并返回持久化对象，供文件块关联领域文件 ID。 */
    private LogicalDiscFilePO upsert(File file) {
        LogicalDiscFilePO po = fileConverter.toPO(file);
        return logicalDiscFileService.saveOrUpdate(po) ? po : null;
    }

    private void saveBlocks(LogicalDiscFilePO filePO, List<FileBlock> blocks) {
        List<LogicalDiscFileChunkPO> rows = java.util.stream.IntStream.range(0, blocks.size())
                .mapToObj(index -> fileConverter.toBlockPO(blocks.get(index), filePO.getId(), index + 1))
                .toList();
        logicalDiscFileChunkService.saveBatch(rows);
    }

    /** 普通文件不写关系；跨盘文件每涉及一张逻辑盘写一行。 */
    private void saveCrossDiscRelations(File file, List<FileBlock> blocks) {
        Long fileId = file.getFileId().value();
        fileCrossDiscService.removePhysicallyByFileIds(List.of(fileId));
        if (!file.isCrossDisc()) {
            return;
        }
        List<FileCrossDiscPO> rows = blocks.stream()
                .map(FileBlock::getLogicalDiscId)
                .distinct()
                .map(logicalDiscId -> FileCrossDiscPO.builder()
                        .fileId(fileId)
                        .logicalDiscId(logicalDiscId.value())
                        .build())
                .toList();
        fileCrossDiscService.saveBatch(rows);
    }

    private List<FileBlock> findBlocksByFile(LogicalDiscFilePO filePO) {
        LambdaQueryWrapper<LogicalDiscFileChunkPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFileChunkPO::getLogicalDiscFileId, filePO.getId())
                .orderByAsc(LogicalDiscFileChunkPO::getSequenceNo)
                .orderByAsc(LogicalDiscFileChunkPO::getId);
        FileId fileId = FileId.builder().value(filePO.getFileId()).build();
        return logicalDiscFileChunkService.list(wrapper).stream()
                .map(block -> toBlock(fileId, block))
                .toList();
    }

    private FileBlock toBlock(FileId fileId, LogicalDiscFileChunkPO block) {
        BlockLocation location = block.getLogicalDiscId() != null && block.getLogicalOffset() != null
                ? BlockLocation.of(
                        LogicalDiscId.builder().value(block.getLogicalDiscId()).build(),
                        block.getLogicalOffset())
                : null;
        return new FileBlock(
                FileBlockId.builder().value(block.getChunkId()).build(),
                location,
                fileId,
                BlockSize.of(block.getChunkSize()),
                block.getChunkPath());
    }

}
