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
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.infrastructure.converter.ProcessConverter;
import org.dxy.infrastructure.dao.mapper.ProcessMapper;
import org.dxy.type.po.ProcessPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 仓储实现：统一流程表。
 */
@Repository
@RequiredArgsConstructor
public class ProcessRepositoryImpl implements ProcessRepository {

    private final ProcessMapper processMapper;
    private final ProcessConverter processConverter;

    @Override
    public boolean hasRunning(TaskId taskId) {
        if (taskId == null) {
            return false;
        }
        LambdaQueryWrapper<ProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessPO::getTaskId, taskId.value())
                .eq(ProcessPO::getStatus, ProcessStatus.RUNNING.name());
        return processMapper.selectCount(wrapper) > 0;
    }

    @Override
    public boolean existsByTaskId(TaskId taskId, ProcessType processType) {
        if (taskId == null || processType == null) {
            return false;
        }
        LambdaQueryWrapper<ProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessPO::getTaskId, taskId.value())
                .eq(ProcessPO::getProcessType, processType.name());
        return processMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void save(Burn process) {
        savePO(processConverter.toPO(process));
    }

    @Override
    public void save(Scan process) {
        savePO(processConverter.toPO(process));
    }

    @Override
    public void save(Move process) {
        savePO(processConverter.toPO(process));
    }

    @Override
    public void save(Fetch process) {
        savePO(processConverter.toPO(process));
    }

    @Override
    public void save(Flip process) {
        savePO(processConverter.toPO(process));
    }

    private void savePO(ProcessPO po) {
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        ProcessPO existing = processMapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(now);
            processMapper.insert(po);
        } else {
            processMapper.updateById(po);
        }
    }
}
