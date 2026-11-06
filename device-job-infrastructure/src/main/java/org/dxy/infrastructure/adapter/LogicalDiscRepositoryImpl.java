package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.LogicalDisc;
import org.dxy.domain.model.aggregate.LogicalDiscFile;
import org.dxy.domain.model.vo.LogicalDiscChunk;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.port.repository.LogicalDiscRepository;
import org.dxy.infrastructure.converter.LogicalDiscConverter;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileChunkMapper;
import org.dxy.infrastructure.dao.mapper.LogicalDiscFileMapper;
import org.dxy.infrastructure.dao.mapper.LogicalDiscMapper;
import org.dxy.type.po.LogicalDiscFileChunkPO;
import org.dxy.type.po.LogicalDiscFilePO;
import org.dxy.type.po.LogicalDiscPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 仓储实现：逻辑盘根状态与文件/文件块分离存储，避免加载海量文件到聚合。
 */
@Repository
@RequiredArgsConstructor
public class LogicalDiscRepositoryImpl implements LogicalDiscRepository {

    private final LogicalDiscMapper logicalDiscMapper;
    private final LogicalDiscFileMapper logicalDiscFileMapper;
    private final LogicalDiscFileChunkMapper logicalDiscFileChunkMapper;
    private final LogicalDiscConverter logicalDiscConverter;

    @Override
    public Optional<LogicalDisc> findById(LogicalDiscId logicalDiscId) {
        return Optional.ofNullable(logicalDiscConverter.toDomain(
                logicalDiscMapper.selectById(logicalDiscId.value())));
    }

    @Override
    public Optional<LogicalDisc> findByIdForUpdate(LogicalDiscId logicalDiscId) {
        QueryWrapper<LogicalDiscPO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", logicalDiscId.value()).last("limit 1 for update");
        return Optional.ofNullable(logicalDiscConverter.toDomain(
                logicalDiscMapper.selectOne(wrapper)));
    }

    @Override
    public Optional<LogicalDisc> findOpenForUpdate() {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStatus, LogicalDiscStatus.OPEN.name())
                .orderByAsc(LogicalDiscPO::getId)
                .last("limit 1 for update");
        return Optional.ofNullable(logicalDiscConverter.toDomain(
                logicalDiscMapper.selectOne(wrapper)));
    }

    @Override
    public Optional<LogicalDiscFile> findFileByFileId(Long fileId) {
        if (fileId == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<LogicalDiscFilePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFilePO::getFileId, fileId).last("limit 1");
        LogicalDiscFilePO filePO = logicalDiscFileMapper.selectOne(wrapper);
        return filePO == null ? Optional.empty() : Optional.of(toDomain(filePO));
    }

    @Override
    public List<LogicalDisc> findByStatus(LogicalDiscStatus status) {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscPO::getStatus, status.name()).orderByAsc(LogicalDiscPO::getId);
        return logicalDiscMapper.selectList(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public List<LogicalDisc> findAll() {
        LambdaQueryWrapper<LogicalDiscPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(LogicalDiscPO::getId);
        return logicalDiscMapper.selectList(wrapper).stream()
                .map(logicalDiscConverter::toDomain)
                .toList();
    }

    @Override
    public Set<Long> findBoundDiscIds() {
        QueryWrapper<LogicalDiscPO> wrapper = new QueryWrapper<>();
        wrapper.select("disc_id").isNotNull("disc_id");
        return logicalDiscMapper.selectObjs(wrapper).stream()
                .filter(value -> value != null)
                .map(value -> ((Number) value).longValue())
                .collect(Collectors.toSet());
    }

    @Override
    public void save(LogicalDisc logicalDisc) {
        LogicalDiscPO po = logicalDiscConverter.toPO(logicalDisc);
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        LogicalDiscPO existing = logicalDiscMapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(now);
            logicalDiscMapper.insert(po);
        } else {
            logicalDiscMapper.updateById(po);
        }
    }

    @Override
    public void saveFile(LogicalDiscFile file, int sequenceNo) {
        LogicalDiscFilePO filePO = logicalDiscConverter.toFilePO(file, sequenceNo);
        filePO.setCreateTime(LocalDateTime.now());
        logicalDiscFileMapper.insert(filePO);
        List<LogicalDiscChunk> chunks = file.chunks();
        for (int chunkIndex = 0; chunkIndex < chunks.size(); chunkIndex++) {
            LogicalDiscChunk chunk = chunks.get(chunkIndex);
            LogicalDiscFileChunkPO chunkPO = logicalDiscConverter.toChunkPO(
                    chunk.chunkId(), chunk.chunkSize(), chunk.chunkPath(), filePO.getId(), chunkIndex + 1);
            logicalDiscFileChunkMapper.insert(chunkPO);
        }
    }

    private LogicalDiscFile toDomain(LogicalDiscFilePO filePO) {
        LambdaQueryWrapper<LogicalDiscFileChunkPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LogicalDiscFileChunkPO::getLogicalDiscFileId, filePO.getId())
                .orderByAsc(LogicalDiscFileChunkPO::getSequenceNo)
                .orderByAsc(LogicalDiscFileChunkPO::getId);
        List<LogicalDiscChunk> chunks = logicalDiscFileChunkMapper.selectList(wrapper).stream()
                .map(chunk -> new LogicalDiscChunk(chunk.getChunkId(), chunk.getChunkSize(), chunk.getChunkPath()))
                .toList();
        return new LogicalDiscFile(
                LogicalDiscId.builder().value(filePO.getLogicalDiscId()).build(),
                filePO.getFileId(),
                filePO.getFileSize(),
                filePO.getFilePath(),
                chunks);
    }
}
