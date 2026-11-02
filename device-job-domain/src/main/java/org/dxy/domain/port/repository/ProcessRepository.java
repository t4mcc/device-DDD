package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.ProcessInstance;

import java.util.List;

/**
 * 流程实例仓储端口（应用层定义，基础设施实现）。
 */
public interface ProcessRepository {

    void save(ProcessInstance instance);

    ProcessInstance load(Long processId);

    void delete(Long processId);

    /** 进程重启后待恢复的 RUNNING 实例。 */
    List<ProcessInstance> findRunning();
}
