package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.dao.mapper.ProcessRecordMapper;
import org.dxy.type.po.ProcessPO;
import org.dxy.type.vo.ProcessRecordVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 统一流程只读查询：直接读取唯一的 ProcessPO。
 */
@Component
@RequiredArgsConstructor
public class ProcessQueryService {

    private final ProcessRecordMapper processRecordMapper;

    public List<ProcessRecordVO> findByTaskId(Long taskId) {
        if (taskId == null) {
            return List.of();
        }
        LambdaQueryWrapper<ProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessPO::getTaskId, taskId)
                .orderByAsc(ProcessPO::getId);
        return processRecordMapper.selectList(wrapper).stream()
                .map(this::toVO)
                .toList();
    }

    private ProcessRecordVO toVO(ProcessPO po) {
        return ProcessRecordVO.builder()
                .processId(po.getId())
                .taskId(po.getTaskId())
                .processType(po.getProcessType())
                .status(po.getStatus())
                .discId(po.getDiscId())
                .driveId(po.getDriveId())
                .logicalDiscId(po.getLogicalDiscId())
                .deviceId(po.getDeviceId())
                .build();
    }
}
