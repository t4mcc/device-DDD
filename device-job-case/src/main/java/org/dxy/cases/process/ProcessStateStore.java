package org.dxy.cases.process;

import org.dxy.domain.port.repository.ProcessRepository;

import org.dxy.domain.model.aggregate.ProcessInstance;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 流程实例存储：内存缓存 + 持久化（写穿）。
 */
@Component
@RequiredArgsConstructor
public class ProcessStateStore {

    private final Map<Long, ProcessInstance> cache = new ConcurrentHashMap<>();
    private final ProcessRepository repository;

    public void save(ProcessInstance instance) {
        if (instance == null || instance.getProcessId() == null) {
            return;
        }
        instance.setUpdateTime(LocalDateTime.now());
        cache.put(instance.getProcessId(), instance);
        repository.save(instance);
    }

    public ProcessInstance get(Long processId) {
        if (processId == null) {
            return null;
        }
        ProcessInstance instance = cache.get(processId);
        if (instance == null) {
            instance = repository.getById(processId);
            if (instance != null) {
                cache.put(processId, instance);
            }
        }
        return instance;
    }

    public void remove(Long processId) {
        if (processId == null) {
            return;
        }
        cache.remove(processId);
        repository.removeById(processId);
    }

    public List<ProcessInstance> findRunning() {
        return repository.listRunning();
    }
}
