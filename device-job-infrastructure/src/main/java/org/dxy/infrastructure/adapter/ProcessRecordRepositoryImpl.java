package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.process.Burn;
import org.dxy.domain.model.aggregate.process.Fetch;
import org.dxy.domain.model.aggregate.process.Flip;
import org.dxy.domain.model.aggregate.process.Move;
import org.dxy.domain.model.aggregate.process.Scan;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.ProcessRecordRepository;
import org.dxy.infrastructure.converter.ProcessRecordConverter;
import org.dxy.infrastructure.dao.mapper.ProcessRecordMapper;
import org.dxy.type.po.ProcessPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 仓储实现：统一流程表。
 */
@Repository
@RequiredArgsConstructor
public class ProcessRecordRepositoryImpl implements ProcessRecordRepository {

    private final ProcessRecordMapper processRecordMapper;
    private final ProcessRecordConverter processRecordConverter;

    @Override
    public boolean hasRunning(TaskId taskId) {
        if (taskId == null) {
            return false;
        }
        LambdaQueryWrapper<ProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessPO::getTaskId, taskId.value())
                .eq(ProcessPO::getStatus, ProcessStatus.RUNNING.name());
        return processRecordMapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsByTaskId(TaskId taskId, ProcessType processType) {
        if (taskId == null || processType == null) {
            return false;
        }
        LambdaQueryWrapper<ProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessPO::getTaskId, taskId.value())
                .eq(ProcessPO::getProcessType, processType.name());
        return processRecordMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void save(Burn process) {
        savePO(processRecordConverter.toPO(process));
    }

    @Override
    public void save(Scan process) {
        savePO(processRecordConverter.toPO(process));
    }

    @Override
    public void save(Move process) {
        savePO(processRecordConverter.toPO(process));
    }

    @Override
    public void save(Fetch process) {
        savePO(processRecordConverter.toPO(process));
    }

    @Override
    public void save(Flip process) {
        savePO(processRecordConverter.toPO(process));
    }

    private void savePO(ProcessPO po) {
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        ProcessPO existing = processRecordMapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(now);
            processRecordMapper.insert(po);
        } else {
            processRecordMapper.updateById(po);
        }
    }
}
