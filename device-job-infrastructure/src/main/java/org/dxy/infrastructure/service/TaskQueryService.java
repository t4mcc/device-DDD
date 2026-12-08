package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.infrastructure.converter.TaskSpecCodec;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.po.TaskPO;
import org.dxy.type.vo.TaskDetailVO;
import org.dxy.type.vo.TaskPageVO;
import org.dxy.type.vo.TaskSummaryVO;
import org.dxy.type.vo.TaskVO;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 任务只读查询：直接读取 task 表，并复用流程查询读取 process。
 */
@Component
@RequiredArgsConstructor
public class TaskQueryService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final TaskService taskService;
    private final ProcessQueryService processQueryService;
    private final TaskSpecCodec taskSpecCodec;

    /**
     * 任务分页列表。
     */
    public TaskPageVO list(String status, String taskType, Integer page, Integer size) {
        long currentPage = normalizePage(page);
        long pageSize = normalizeSize(size);
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(TaskPO::getStatus, parseStatus(status).name());
        }
        if (taskType != null && !taskType.isBlank()) {
            wrapper.eq(TaskPO::getTaskType, parseType(taskType).name());
        }
        wrapper.orderByDesc(TaskPO::getCreateTime)
                .orderByDesc(TaskPO::getId);
        Page<TaskPO> result = taskService.page(new Page<>(currentPage, pageSize), wrapper);
        List<TaskVO> items = result.getRecords() == null
                ? List.of()
                : result.getRecords().stream().map(this::toVO).toList();
        return TaskPageVO.builder()
                .items(items)
                .total(result.getTotal())
                .page(currentPage)
                .size(pageSize)
                .build();
    }

    /**
     * 全局任务状态汇总。
     */
    public TaskSummaryVO summary() {
        long total = taskService.count();
        return TaskSummaryVO.builder()
                .total(total)
                .pending(countStatus(TaskStatus.PENDING))
                .running(countStatus(TaskStatus.RUNNING))
                .success(countStatus(TaskStatus.SUCCESS))
                .failed(countStatus(TaskStatus.FAILED))
                .cancelled(countStatus(TaskStatus.CANCELLED))
                .build();
    }

    /**
     * 任务详情：任务字段 + 流程记录。
     *
     * @return 任务不存在时返回 null
     */
    public TaskDetailVO detail(Long taskId) {
        if (taskId == null) {
            return null;
        }
        TaskPO po = taskService.getById(taskId);
        if (po == null) {
            return null;
        }
        return TaskDetailVO.builder()
                .task(toVO(po))
                .processes(processQueryService.findByTaskId(taskId))
                .build();
    }

    private long countStatus(TaskStatus status) {
        LambdaQueryWrapper<TaskPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TaskPO::getStatus, status.name());
        return taskService.count(wrapper);
    }

    private long normalizePage(Integer page) {
        long value = page == null ? DEFAULT_PAGE : page;
        if (value < 1) {
            throw new IllegalArgumentException("页码必须大于等于 1");
        }
        return value;
    }

    private long normalizeSize(Integer size) {
        long value = size == null ? DEFAULT_SIZE : size;
        if (value < 1 || value > MAX_SIZE) {
            throw new IllegalArgumentException("每页条数必须在 1 到 " + MAX_SIZE + " 之间");
        }
        return value;
    }

    private TaskStatus parseStatus(String status) {
        try {
            return TaskStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的任务状态: " + status);
        }
    }

    private TaskType parseType(String taskType) {
        try {
            return TaskType.valueOf(taskType.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的任务类型: " + taskType);
        }
    }

    private TaskVO toVO(TaskPO po) {
        return TaskVO.builder()
                .taskId(po.getId())
                .taskCode(po.getTaskCode())
                .taskType(po.getTaskType())
                .spec(taskSpecCodec.toView(po.getSpec(), po.getTaskType()))
                .status(po.getStatus())
                .errorCode(po.getErrorCode())
                .errorReason(po.getErrorReason())
                .createTime(po.getCreateTime())
                .updateTime(po.getUpdateTime())
                .build();
    }
}
