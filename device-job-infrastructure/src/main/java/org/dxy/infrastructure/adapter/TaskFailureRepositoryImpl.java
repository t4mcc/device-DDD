package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.out.TaskFailureRepository;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.infrastructure.dao.mapper.TaskMapper;
import org.dxy.type.po.TaskPO;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** 使用 task 表读模型字段保存失败详情，字段不进入 Task 聚合。 */
@Repository
@RequiredArgsConstructor
public class TaskFailureRepositoryImpl implements TaskFailureRepository {

    private final TaskMapper taskMapper;

    @Override
    public Optional<TaskFailure> getOneByTaskId(TaskId taskId) {
        TaskPO task = taskMapper.selectById(taskId.value());
        if (task == null || (task.getErrorCode() == null && task.getErrorReason() == null)) {
            return Optional.empty();
        }
        return Optional.of(new TaskFailure(task.getErrorCode(), task.getErrorReason()));
    }

    @Override
    public void save(TaskId taskId, String errorCode, String errorReason) {
        UpdateWrapper<TaskPO> update = new UpdateWrapper<>();
        update.eq("id", taskId.value())
                .set("error_code", errorCode)
                .set("error_reason", errorReason)
                .setSql("update_time = NOW()");
        if (taskMapper.update(null, update) == 0) {
            throw new IllegalStateException("任务不存在: " + taskId.value());
        }
    }
}
