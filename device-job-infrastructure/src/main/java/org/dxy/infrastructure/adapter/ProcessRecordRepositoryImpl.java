package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.process.ProcessRecord;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.infrastructure.converter.ProcessRecordConverter;
import org.dxy.infrastructure.dao.mapper.ProcessRecordMapper;
import org.dxy.type.po.ProcessRecordPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 仓储实现：统一流程表。
 */
@Repository
@RequiredArgsConstructor
public class ProcessRecordRepositoryImpl implements ProcessRecordRepository {

    private final ProcessRecordMapper processRecordMapper;
    private final ProcessRecordConverter processRecordConverter;

    @Override
    public Optional<ProcessRecord> find(ProcessType processType, Long processId) {
        if (processType == null || processId == null) {
            return Optional.empty();
        }
        ProcessRecordPO po = processRecordMapper.selectById(processId);
        if (po == null || !processType.name().equals(po.getProcessType())) {
            return Optional.empty();
        }
        return Optional.ofNullable(processRecordConverter.toDomain(po));
    }

    @Override
    public List<ProcessRecord> findByTaskId(TaskId taskId) {
        if (taskId == null) {
            return List.of();
        }
        LambdaQueryWrapper<ProcessRecordPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessRecordPO::getTaskId, taskId.value())
                .orderByAsc(ProcessRecordPO::getId);
        return processRecordMapper.selectList(wrapper).stream()
                .map(processRecordConverter::toDomain)
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    @Override
    public void save(ProcessRecord processRecord) {
        ProcessRecordPO po = processRecordConverter.toPO(processRecord);
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        ProcessRecordPO existing = processRecordMapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(now);
            processRecordMapper.insert(po);
        } else {
            processRecordMapper.updateById(po);
        }
    }
}
