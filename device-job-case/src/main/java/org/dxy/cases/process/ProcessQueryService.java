package org.dxy.cases.process;

import lombok.RequiredArgsConstructor;
import org.dxy.type.vo.CompensationEntryView;
import org.dxy.type.vo.ProcessInstanceView;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 流程实例只读查询：运行中返回实时状态；成功实例已完成并删除。
 */
@Service
@RequiredArgsConstructor
public class ProcessQueryService {

    private final ProcessStateStore stateStore;

    public ProcessInstanceView byTaskId(Long taskId) {
        return toView(stateStore.get(taskId));
    }

    public List<ProcessInstanceView> runningByDevice(Long deviceId) {
        return stateStore.findRunning().stream()
                .filter(instance -> deviceId == null
                        || deviceId.equals(new ProcessContext(instance).deviceIdRaw()))
                .map(this::toView)
                .toList();
    }

    private ProcessInstanceView toView(ProcessInstance instance) {
        if (instance == null) {
            return null;
        }
        List<CompensationEntryView> log = instance.getCompensationLog().stream()
                .map(entry -> CompensationEntryView.builder()
                        .action(entry.getAction())
                        .completedAt(entry.getCompletedAt())
                        .build())
                .toList();
        return ProcessInstanceView.builder()
                .processId(instance.getProcessId())
                .definitionKey(instance.getDefinitionKey())
                .currentState(instance.getCurrentState())
                .status(instance.getStatus() != null ? instance.getStatus().name() : null)
                .inFlightAction(instance.getInFlightAction())
                .cancelRequested(instance.isCancelRequested())
                .lastError(instance.getLastError())
                .compensationLog(log)
                .lastProgressAt(instance.getLastProgressAt())
                .deadline(instance.getDeadline())
                .updateTime(instance.getUpdateTime())
                .build();
    }
}
