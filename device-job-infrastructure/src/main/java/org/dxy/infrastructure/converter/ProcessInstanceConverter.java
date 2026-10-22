package org.dxy.infrastructure.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.process.CompensationEntry;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.type.po.ProcessInstancePO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ProcessInstance ↔ ProcessInstancePO（context/补偿日志以 JSON 存储）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessInstanceConverter {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private static final TypeReference<List<CompensationEntry>> LOG_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;

    public ProcessInstancePO toPO(ProcessInstance instance) {
        return ProcessInstancePO.builder()
                .processId(instance.getProcessId())
                .definitionKey(instance.getDefinitionKey())
                .currentState(instance.getCurrentState())
                .inFlightAction(instance.getInFlightAction())
                .status(instance.getStatus() != null ? instance.getStatus().name() : null)
                .contextJson(write(instance.getContext()))
                .compensationLogJson(write(instance.getCompensationLog()))
                .retryCount(instance.getRetryCount())
                .maxRetries(instance.getMaxRetries())
                .cancelRequested(instance.isCancelRequested())
                .lastError(instance.getLastError())
                .lastProgressAt(instance.getLastProgressAt())
                .deadline(instance.getDeadline())
                .updateTime(instance.getUpdateTime())
                .build();
    }

    public ProcessInstance toDomain(ProcessInstancePO po) {
        if (po == null) {
            return null;
        }
        return ProcessInstance.builder()
                .processId(po.getProcessId())
                .definitionKey(po.getDefinitionKey())
                .currentState(po.getCurrentState())
                .inFlightAction(po.getInFlightAction())
                .status(po.getStatus() != null ? ProcessStatus.valueOf(po.getStatus()) : ProcessStatus.RUNNING)
                .context(readMap(po.getContextJson()))
                .compensationLog(readLog(po.getCompensationLogJson()))
                .retryCount(po.getRetryCount() != null ? po.getRetryCount() : 0)
                .maxRetries(po.getMaxRetries() != null ? po.getMaxRetries() : 0)
                .cancelRequested(po.getCancelRequested() != null && po.getCancelRequested())
                .lastError(po.getLastError())
                .lastProgressAt(po.getLastProgressAt())
                .deadline(po.getDeadline())
                .updateTime(po.getUpdateTime())
                .build();
    }

    private String write(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("序列化流程状态失败", ex);
        }
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            log.warn("[ProcessInstanceConverter] context 解析失败", ex);
            return new HashMap<>();
        }
    }

    private List<CompensationEntry> readLog(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(json, LOG_TYPE);
        } catch (Exception ex) {
            log.warn("[ProcessInstanceConverter] compensationLog 解析失败", ex);
            return new ArrayList<>();
        }
    }
}
