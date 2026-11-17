package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.ProcessInstance;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.infrastructure.converter.ProcessInstanceConverter;
import org.dxy.infrastructure.dao.service.ProcessInstanceService;
import org.dxy.type.po.ProcessInstancePO;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 流程实例仓储实现：process_instance 表 ↔ ProcessInstance。
 */
@Repository
@RequiredArgsConstructor
public class ProcessRepositoryImpl
        extends AbstractRepository<ProcessInstance, Long, ProcessInstancePO, ProcessInstanceService>
        implements ProcessRepository {

    private final ProcessInstanceService service;
    private final ProcessInstanceConverter converter;

    @Override
    protected ProcessInstanceService service() { return service; }

    @Override
    protected ProcessInstancePO toPO(ProcessInstance instance) { return converter.toPO(instance); }

    @Override
    protected ProcessInstance toDomain(ProcessInstancePO po) { return converter.toDomain(po); }

    @Override
    protected Long toDatabaseId(Long processId) { return processId; }

    @Override
    public List<ProcessInstance> listRunning() {
        LambdaQueryWrapper<ProcessInstancePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessInstancePO::getStatus, ProcessStatus.RUNNING.name());
        return service.list(wrapper).stream().map(converter::toDomain).toList();
    }

}
