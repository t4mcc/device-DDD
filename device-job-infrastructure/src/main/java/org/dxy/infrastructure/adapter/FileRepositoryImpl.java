package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.FileRepository;
import org.dxy.infrastructure.converter.FileConverter;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileMapper;
import org.dxy.type.po.LogicalDiscFilePO;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 仓储实现：文件归档状态聚合。
 */
@Repository
@RequiredArgsConstructor
public class FileRepositoryImpl implements FileRepository {

    private final LogicalDiscFileMapper logicalDiscFileMapper;
    private final FileConverter fileConverter;

    @Override
    public Optional<File> findById(FileId fileId) {
        return findByFileId(fileId.value())
                .map(fileConverter::toDomain);
    }

    @Override
    public List<File> findByLogicalDiscId(LogicalDiscId logicalDiscId) {
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFilePO::getLogicalDiscId, logicalDiscId.value())
                .orderByAsc(LogicalDiscFilePO::getSequenceNo);
        return logicalDiscFileMapper.selectList(wrapper).stream()
                .map(fileConverter::toDomain)
                .toList();
    }

    @Override
    public List<File> findByFileIds(List<FileId> fileIds) {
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
    public void save(File file) {
        LogicalDiscFilePO po = fileConverter.toPO(file);
        LogicalDiscFilePO existing = findByFileId(file.getFileId().value()).orElse(null);
        if (existing == null) {
            logicalDiscFileMapper.insert(po);
        } else {
            po.setId(existing.getId());
            po.setCreateTime(existing.getCreateTime());
            logicalDiscFileMapper.updateById(po);
        }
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
