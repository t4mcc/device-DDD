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
import org.dxy.infrastructure.dao.mapper.FileCrossDiscMapper;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileChunkMapper;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileMapper;
import org.dxy.type.po.FileCrossDiscPO;
import org.dxy.type.po.LogicalDiscFileChunkPO;
import org.dxy.type.po.LogicalDiscFilePO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 仓储实现：文件元数据、归档状态、跨盘关系和文件块。
 */
@Repository
@RequiredArgsConstructor
public class FileRepositoryImpl implements FileRepository {

    private final LogicalDiscFileMapper logicalDiscFileMapper;
    private final LogicalDiscFileChunkMapper logicalDiscFileChunkMapper;
    private final FileCrossDiscMapper fileCrossDiscMapper;
    private final FileConverter fileConverter;

    @Override
    public File getById(FileId fileId) {
        if (fileId == null) {
            return null;
        }
        return findByFileId(fileId.value())
                .map(fileConverter::toDomain)
                .orElse(null);
    }

    @Override
    public Optional<File> getByIdForUpdate(FileId fileId) {
        if (fileId == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFilePO::getFileId, fileId.value()).last("limit 1 for update");
        return Optional.ofNullable(logicalDiscFileMapper.selectOne(wrapper))
                .map(fileConverter::toDomain);
    }

    @Override
    public List<File> listByLogicalDiscId(LogicalDiscId logicalDiscId) {
        if (logicalDiscId == null) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscFileChunkPO> chunkWrapper = new LambdaQueryWrapper<>();
        chunkWrapper.select(LogicalDiscFileChunkPO::getLogicalDiscFileId)
                .eq(LogicalDiscFileChunkPO::getLogicalDiscId, logicalDiscId.value());
        List<Long> fileRowIds = logicalDiscFileChunkMapper.selectList(chunkWrapper).stream()
                .map(LogicalDiscFileChunkPO::getLogicalDiscFileId)
                .distinct()
                .toList();
        if (fileRowIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LogicalDiscFilePO::getId, fileRowIds).orderByAsc(LogicalDiscFilePO::getId);
        return logicalDiscFileMapper.selectList(wrapper).stream()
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
        return logicalDiscFileMapper.selectList(wrapper).stream()
                .map(fileConverter::toDomain)
                .toList();
    }

    @Override
    public List<FileBlock> listBlocksByFileId(FileId fileId) {
        if (fileId == null) {
            return List.of();
        }
        return findByFileId(fileId.value())
                .map(this::findBlocksByFile)
                .orElse(List.of());
    }

    @Override
    public boolean isCrossDisc(FileId fileId) {
        if (fileId == null) {
            return false;
        }
        LogicalDiscFilePO po = findByFileId(fileId.value()).orElse(null);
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
        return fileCrossDiscMapper.selectList(wrapper).stream()
                .map(row -> LogicalDiscId.builder().value(row.getLogicalDiscId()).build())
                .toList();
    }

    @Override
    public void save(File file) {
        upsert(file);
    }

    @Override
    public void save(File file, List<FileBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) {
            throw new IllegalArgumentException("文件块列表不能为空: " + file.getFileId().value());
        }
        for (FileBlock block : blocks) {
            if (!file.getFileId().equals(block.getFileId())) {
                throw new IllegalArgumentException("文件块不属于当前文件: " + block.getBlockId().value());
            }
            if (block.getLogicalDiscId() == null) {
                throw new IllegalArgumentException("文件块未分配逻辑盘: " + block.getBlockId().value());
            }
            if (block.getAllocatedSize() == null || block.getStartOffsetBytes() == null) {
                throw new IllegalArgumentException("文件块未分配逻辑盘地址: " + block.getBlockId().value());
            }
        }
        LogicalDiscFilePO inserted = upsert(file);
        if (inserted != null) {
            saveBlocks(inserted, blocks);
            saveCrossDiscRelations(file, blocks);
        }
    }

    /**
     * 保存文件行；返回新插入的行，更新时返回 null。
     */
    private LogicalDiscFilePO upsert(File file) {
        LogicalDiscFilePO po = fileConverter.toPO(file);
        LogicalDiscFilePO existing = findByFileId(file.getFileId().value()).orElse(null);
        if (existing == null) {
            po.setCreateTime(LocalDateTime.now());
            logicalDiscFileMapper.insert(po);
            return po;
        }
        // 文件块和入盘顺序不可变，更新时只回写归档状态
        po.setId(existing.getId());
        po.setCreateTime(existing.getCreateTime());
        logicalDiscFileMapper.updateById(po);
        return null;
    }

    private void saveBlocks(LogicalDiscFilePO filePO, List<FileBlock> blocks) {
        for (int blockIndex = 0; blockIndex < blocks.size(); blockIndex++) {
            LogicalDiscFileChunkPO blockPO = fileConverter.toBlockPO(blocks.get(blockIndex), filePO.getId(), blockIndex + 1);
            logicalDiscFileChunkMapper.insert(blockPO);
        }
    }

    /** 普通文件不写关系；跨盘文件每涉及一张逻辑盘写一行。 */
    private void saveCrossDiscRelations(File file, List<FileBlock> blocks) {
        Long fileId = file.getFileId().value();
        LambdaQueryWrapper<FileCrossDiscPO> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(FileCrossDiscPO::getFileId, fileId);
        fileCrossDiscMapper.delete(deleteWrapper);
        if (!file.isCrossDisc()) {
            return;
        }
        blocks.stream()
                .map(FileBlock::getLogicalDiscId)
                .distinct()
                .forEach(logicalDiscId -> fileCrossDiscMapper.insert(FileCrossDiscPO.builder()
                        .fileId(fileId)
                        .logicalDiscId(logicalDiscId.value())
                        .build()));
    }

    private List<FileBlock> findBlocksByFile(LogicalDiscFilePO filePO) {
        LambdaQueryWrapper<LogicalDiscFileChunkPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFileChunkPO::getLogicalDiscFileId, filePO.getId())
                .orderByAsc(LogicalDiscFileChunkPO::getSequenceNo)
                .orderByAsc(LogicalDiscFileChunkPO::getId);
        FileId fileId = FileId.builder().value(filePO.getFileId()).build();
        return logicalDiscFileChunkMapper.selectList(wrapper).stream()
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

    private Optional<LogicalDiscFilePO> findByFileId(Long fileId) {
        if (fileId == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFilePO::getFileId, fileId).last("limit 1");
        return Optional.ofNullable(logicalDiscFileMapper.selectOne(wrapper));
    }
}
