package org.dxy.application.port.out;

import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.TaskPO;

/**
 * 任务 UI 数据端口。
 *
 * <p>任务只是对外展示的 UI 数据，不属于刻录领域。应用层通过本端口
 * 直接创建/更新展示记录，领域（Burn）不感知任务概念。</p>
 */
public interface TaskRecordPort {

    TaskPO saveTaskRecord(TaskId taskId, TaskType taskType, String status);

    void updateStatus(TaskId taskId, String status);

    void updateStatus(TaskId taskId, String status, String errorCode, String errorMessage);
}
