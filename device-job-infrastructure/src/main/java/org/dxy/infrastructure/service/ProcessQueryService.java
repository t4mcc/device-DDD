package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.converter.ProcessSpecCodec;
import org.dxy.infrastructure.dao.mapper.ProcessMapper;
import org.dxy.type.po.ProcessPO;
import org.dxy.type.vo.ProcessVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 统一流程只读查询：直接读取唯一的 ProcessPO。
 */
@Component
@RequiredArgsConstructor
public class ProcessQueryService {

    private final ProcessMapper processMapper;
    private final ProcessSpecCodec processSpecCodec;

    public List<ProcessVO> findByTaskId(Long taskId) {
        if (taskId == null) {
            return List.of();
        }
        LambdaQueryWrapper<ProcessPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProcessPO::getTaskId, taskId)
                .orderByAsc(ProcessPO::getId);
        return processMapper.selectList(wrapper).stream()
                .map(this::toVO)
                .toList();
    }

    private ProcessVO toVO(ProcessPO po) {
        return ProcessVO.builder()
                .processId(po.getId())
                .taskId(po.getTaskId())
                .processType(po.getProcessType())
                .spec(processSpecCodec.toView(po.getSpec(), po.getProcessType()))
                .status(po.getStatus())
                .build();
    }
}
