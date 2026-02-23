package org.dxy.infrastructure.persistent.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.api.po.TaskPO;

import java.util.Map;

/**
 * @description 任务服务接口
 * @author dxy
 * @createTime 2026/1/28 23:02
 */
public interface TaskService extends IService<TaskPO> {
    Map<String, Long> countByStatus();

    void clearAll();
}