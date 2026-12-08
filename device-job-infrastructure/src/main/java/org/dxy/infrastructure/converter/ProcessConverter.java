package org.dxy.infrastructure.converter;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.vo.ProcessStatus;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.po.ProcessPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：通用流程聚合 <-> 统一流程表；流程参数统一由 spec JSON 表达。
 */
@Component
@RequiredArgsConstructor
public class ProcessConverter {

    private final ProcessSpecCodec processSpecCodec;

    public ProcessPO toPO(Process process) {
        return ProcessPO.builder()
                .id(process.getProcessId().value())
                .taskId(process.getTaskId().value())
                .processType(process.getProcessType().name())
                .spec(processSpecCodec.encode(process.getSpec()))
                .status(process.getStatus() != null ? process.getStatus().name() : null)
                .attemptCount(process.getAttemptCount())
                .build();
    }

    public Process toDomain(ProcessPO po) {
        if (po == null) {
            return null;
        }
        ProcessType type = ProcessType.valueOf(po.getProcessType());
        return Process.load(
                ProcessId.builder().value(po.getId()).build(),
                TaskId.builder().value(po.getTaskId()).build(),
                processSpecCodec.decode(po.getSpec(), type),
                po.getStatus() != null ? ProcessStatus.valueOf(po.getStatus()) : ProcessStatus.RUNNING,
                po.getAttemptCount() != null ? po.getAttemptCount() : 0);
    }
}
